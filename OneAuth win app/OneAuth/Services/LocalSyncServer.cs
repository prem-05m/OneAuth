using System;
using System.IO;
using System.Net;
using System.Net.Sockets;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using System.Text.Json.Nodes;
using System.Threading;
using System.Threading.Tasks;
using System.Linq;
using System.Collections.Generic;

namespace OneAuth.Services
{
    public class LocalSyncServer
    {
        private TcpListener? _listener;
        private CancellationTokenSource? _cts;
        private byte[]? _sharedKey;
        private bool _isRunning;
        private Thread? _serverThread;

        public static event Action? SyncCompleted;
        public static event Action<string>? LogMessage;
        public static event Func<int, int, Task<bool>>? OnSyncRequestReceived;

        public int Port { get; private set; }

        public LocalSyncServer(byte[] sharedKey)
        {
            _sharedKey = sharedKey;
        }

        public void Start()
        {
            _listener = new TcpListener(IPAddress.Any, 0);
            _listener.Start();
            Port = ((IPEndPoint)_listener.LocalEndpoint).Port;
            _cts = new CancellationTokenSource();
            _isRunning = true;

            _serverThread = new Thread(() => AcceptClients(_cts.Token));
            _serverThread.IsBackground = true;
            _serverThread.Start();
        }

        private async void AcceptClients(CancellationToken token)
        {
            while (_isRunning && !token.IsCancellationRequested)
            {
                try
                {
                    var client = await _listener!.AcceptTcpClientAsync();
                    _ = HandleClientAsync(client);
                }
                catch { }
            }
        }

        private async Task HandleClientAsync(TcpClient client)
        {
            try
            {
                using (client)
                using (var stream = client.GetStream())
                using (var reader = new StreamReader(stream, Encoding.UTF8))
                {
                    var requestLine = await reader.ReadLineAsync();
                    if (string.IsNullOrEmpty(requestLine)) return;

                    var parts = requestLine.Split(' ');
                    if (parts.Length < 3) return;

                    var method = parts[0];
                    var url = parts[1];
                    
                    int contentLength = 0;
                    string authHeader = "";

                    while (true)
                    {
                        var line = await reader.ReadLineAsync();
                        if (line == null) break;
                        if (line.StartsWith("Content-Length:", StringComparison.OrdinalIgnoreCase))
                        {
                            int.TryParse(line.Substring(15).Trim(), out contentLength);
                        }
                        if (line.StartsWith("Authorization:", StringComparison.OrdinalIgnoreCase))
                        {
                            authHeader = line.Substring(14).Trim();
                        }
                        if (line == "") break;
                    }

                    LogMessage?.Invoke($"[{DateTime.Now:HH:mm:ss}] Request: {method} {url}");

                    if (method == "POST")
                    {
                        var buffer = new char[contentLength];
                        int read = 0;
                        while (read < contentLength)
                        {
                            int r = await reader.ReadAsync(buffer, read, contentLength - read);
                            if (r == 0) break;
                            read += r;
                        }

                        var encryptedBase64 = new string(buffer);
                        var encryptedBytes = Convert.FromBase64String(encryptedBase64);
                        var decryptedBytes = App.CryptoManager.DecryptWithSharedKey(encryptedBytes, _sharedKey);
                        var json = Encoding.UTF8.GetString(decryptedBytes);

                        var document = JsonNode.Parse(json);
                        int authCount = document?["totpAccounts"]?.AsArray()?.Count ?? 0;
                        int passCount = document?["passwordEntries"]?.AsArray()?.Count ?? 0;

                        bool accepted = true;
                        if (OnSyncRequestReceived != null)
                        {
                            accepted = await OnSyncRequestReceived.Invoke(authCount, passCount);
                        }

                        if (accepted)
                        {
                            await ImportPayloadAsync(json);
                            await SendResponseAsync(stream, 200, "OK", "text/plain", "");
                            
                            LogMessage?.Invoke($"[{DateTime.Now:HH:mm:ss}] Imported {decryptedBytes.Length} bytes successfully.");
                            SyncCompleted?.Invoke();
                        }
                        else
                        {
                            await SendResponseAsync(stream, 403, "Forbidden", "text/plain", "Transfer declined");
                            LogMessage?.Invoke($"[{DateTime.Now:HH:mm:ss}] Transfer declined by user.");
                        }
                    }
                    else if (method == "GET")
                    {
                        if (authHeader != $"Bearer {Convert.ToBase64String(_sharedKey)}")
                        {
                            await SendResponseAsync(stream, 401, "Unauthorized", "text/plain", "Unauthorized");
                            return;
                        }

                        var type = url.Contains("type=pass") ? "pass" : (url.Contains("type=auth") ? "auth" : "all");
                        var payload = await GeneratePayloadAsync(type);

                        var decryptedBytes = Encoding.UTF8.GetBytes(payload);
                        var encryptedBytes = App.CryptoManager.EncryptWithSharedKey(decryptedBytes, _sharedKey);
                        var responseBase64 = Convert.ToBase64String(encryptedBytes);

                        await SendResponseAsync(stream, 200, "OK", "text/plain", responseBase64);
                    }
                    else
                    {
                        await SendResponseAsync(stream, 405, "Method Not Allowed", "text/plain", "");
                    }
                }
            }
            catch { }
        }

        private async Task SendResponseAsync(NetworkStream stream, int statusCode, string statusMessage, string contentType, string content)
        {
            var response = $"HTTP/1.1 {statusCode} {statusMessage}\r\n" +
                           $"Content-Type: {contentType}\r\n" +
                           $"Content-Length: {content.Length}\r\n" +
                           $"Connection: close\r\n\r\n" +
                           content;
            var bytes = Encoding.UTF8.GetBytes(response);
            await stream.WriteAsync(bytes, 0, bytes.Length);
        }

        private async Task ImportPayloadAsync(string json)
        {
            try 
            {
                var document = JsonNode.Parse(json);
                if (document == null) return;
                
                var db = await Data.OneAuthDatabase.GetConnectionAsync();
                LogMessage?.Invoke($"[DEBUG] DB connection opened. Parsing {json.Length} chars of JSON.");

                var totpAccountsNode = document["totpAccounts"] as JsonArray;
                if (totpAccountsNode != null)
                {
                    foreach (var accountNode in totpAccountsNode)
                    {
                        var id = accountNode["id"]?.GetValue<string>() ?? Guid.NewGuid().ToString();
                        var providerName = accountNode["providerName"]?.GetValue<string>() ?? "";
                        var accountName = accountNode["accountName"]?.GetValue<string>() ?? "";
                        var algorithm = accountNode["algorithm"]?.GetValue<string>() ?? "SHA1";
                        var digits = accountNode["digits"]?.GetValue<int>() ?? 6;
                        var period = accountNode["period"]?.GetValue<long>() ?? 30;
                        var createdAt = accountNode["createdAt"]?.GetValue<long>() ?? DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();

                        var secretPlaintextBytes = Convert.FromBase64String(accountNode["encryptedSecretBase64"]?.GetValue<string>() ?? "");
                        var secretPlaintext = Encoding.UTF8.GetString(secretPlaintextBytes);
                        
                        var enc = App.CryptoManager.EncryptString(secretPlaintext);

                        var account = new Models.TotpAccount
                        {
                            Id = id,
                            ProviderName = providerName,
                            AccountName = accountName,
                            EncryptedSecret = enc.Ciphertext,
                            SecretIv = enc.Iv,
                            Algorithm = algorithm,
                            Digits = digits,
                            Period = period,
                            CreatedAt = createdAt
                        };

                        var existing = await db.Table<Models.TotpAccount>().Where(a => a.Id == account.Id).FirstOrDefaultAsync();
                        if (existing != null)
                        {
                            await db.UpdateAsync(account);
                            LogMessage?.Invoke($"[DEBUG] Updated TOTP: {account.AccountName}");
                        }
                        else
                        {
                            await db.InsertAsync(account);
                            LogMessage?.Invoke($"[DEBUG] Inserted TOTP: {account.AccountName}");
                        }
                    }
                }

                var passwordsNode = document["passwordEntries"] as JsonArray;
                if (passwordsNode != null)
                {
                    foreach (var pNode in passwordsNode)
                    {
                        var id = pNode["id"]?.GetValue<string>() ?? Guid.NewGuid().ToString();
                        var title = pNode["title"]?.GetValue<string>() ?? "";
                        var providerId = pNode["providerId"]?.GetValue<string>() ?? "";
                        var websiteUrl = pNode["websiteUrl"]?.GetValue<string>();
                        var tags = pNode["tags"]?.GetValue<string>() ?? "";
                        var createdAt = pNode["createdAt"]?.GetValue<long>() ?? DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
                        var updatedAt = pNode["updatedAt"]?.GetValue<long>() ?? DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();

                        var userPlaintextBytes = Convert.FromBase64String(pNode["encryptedUsernameBase64"]?.GetValue<string>() ?? "");
                        var passPlaintextBytes = Convert.FromBase64String(pNode["encryptedPasswordBase64"]?.GetValue<string>() ?? "");
                        
                        var userPlaintext = Encoding.UTF8.GetString(userPlaintextBytes);
                        var passPlaintext = Encoding.UTF8.GetString(passPlaintextBytes);

                        var encUser = App.CryptoManager.EncryptString(userPlaintext);
                        var encPass = App.CryptoManager.EncryptString(passPlaintext);

                        var entry = new Models.PasswordEntry
                        {
                            Id = id,
                            Title = title,
                            ProviderId = providerId,
                            EncryptedUsername = encUser.Ciphertext,
                            UsernameIv = encUser.Iv,
                            EncryptedPassword = encPass.Ciphertext,
                            PasswordIv = encPass.Iv,
                            WebsiteUrl = websiteUrl,
                            Tags = tags,
                            CreatedAt = createdAt,
                            UpdatedAt = updatedAt
                        };

                        var notesB64 = pNode["encryptedNotesBase64"]?.GetValue<string>();
                        if (!string.IsNullOrEmpty(notesB64))
                        {
                            var notesPlaintextBytes = Convert.FromBase64String(notesB64);
                            var notesPlaintext = Encoding.UTF8.GetString(notesPlaintextBytes);
                            var encNotes = App.CryptoManager.EncryptString(notesPlaintext);
                            
                            entry.EncryptedNotes = encNotes.Ciphertext;
                            entry.NotesIv = encNotes.Iv;
                        }

                        var existing = await db.Table<Models.PasswordEntry>().Where(p => p.Id == entry.Id).FirstOrDefaultAsync();
                        if (existing != null)
                        {
                            await db.UpdateAsync(entry);
                            LogMessage?.Invoke($"[DEBUG] Updated Password: {entry.Title}");
                        }
                        else
                        {
                            await db.InsertAsync(entry);
                            LogMessage?.Invoke($"[DEBUG] Inserted Password: {entry.Title}");
                        }
                    }
                }
            }
            catch (Exception ex)
            {
                LogMessage?.Invoke($"[ERROR] Import failed: {ex.Message}\n{ex.StackTrace}");
            }
        }

        private async Task<string> GeneratePayloadAsync(string type)
        {
            var db = await Data.OneAuthDatabase.GetConnectionAsync();
            var totpAccounts = type == "all" || type == "auth" ? await db.Table<Models.TotpAccount>().ToListAsync() : new List<Models.TotpAccount>();
            var passwords = type == "all" || type == "pass" ? await db.Table<Models.PasswordEntry>().ToListAsync() : new List<Models.PasswordEntry>();

            var payload = new
            {
                version = 1,
                totpAccounts = totpAccounts.Select(a => {
                    var secretPlaintext = App.CryptoManager.DecryptString(a.SecretIv, a.EncryptedSecret);
                    return new {
                        id = a.Id,
                        providerName = a.ProviderName,
                        accountName = a.AccountName,
                        encryptedSecretBase64 = Convert.ToBase64String(Encoding.UTF8.GetBytes(secretPlaintext)),
                        secretIvBase64 = "",
                        algorithm = a.Algorithm,
                        digits = a.Digits,
                        period = a.Period,
                        createdAt = a.CreatedAt,
                        isShared = false
                    };
                }),
                passwordEntries = passwords.Select(p => {
                    var userPlaintext = App.CryptoManager.DecryptString(p.UsernameIv, p.EncryptedUsername);
                    var passPlaintext = App.CryptoManager.DecryptString(p.PasswordIv, p.EncryptedPassword);
                    var notesPlaintext = p.EncryptedNotes != null ? App.CryptoManager.DecryptString(p.NotesIv, p.EncryptedNotes) : null;
                    
                    return new {
                        id = p.Id,
                        title = p.Title,
                        providerId = p.ProviderId,
                        encryptedUsernameBase64 = Convert.ToBase64String(Encoding.UTF8.GetBytes(userPlaintext)),
                        usernameIvBase64 = "",
                        encryptedPasswordBase64 = Convert.ToBase64String(Encoding.UTF8.GetBytes(passPlaintext)),
                        passwordIvBase64 = "",
                        encryptedNotesBase64 = notesPlaintext != null ? Convert.ToBase64String(Encoding.UTF8.GetBytes(notesPlaintext)) : null,
                        notesIvBase64 = "",
                        websiteUrl = p.WebsiteUrl,
                        tags = p.Tags,
                        createdAt = p.CreatedAt,
                        updatedAt = p.UpdatedAt
                    };
                })
            };

            return JsonSerializer.Serialize(payload);
        }

        public void Dispose()
        {
            _isRunning = false;
            _listener?.Stop();
        }
    }
}
