using OneAuth.Models;
using OneAuth.Security;
using System.Text.Json;

namespace OneAuth.Data;

public class PasswordRepository
{
    private readonly CryptoManager _crypto;

    public PasswordRepository(CryptoManager crypto) => _crypto = crypto;

    public async Task<List<PasswordEntryUi>> GetAllAsync()
    {
        var db = await OneAuthDatabase.GetConnectionAsync();
        var entries = await db.Table<PasswordEntry>().OrderByDescending(e => e.UpdatedAt).ToListAsync();
        var result = new List<PasswordEntryUi>();
        foreach (var entry in entries)
        {
            try
            {
                var username = _crypto.DecryptString(entry.UsernameIv, entry.EncryptedUsername);
                var password = _crypto.DecryptString(entry.PasswordIv, entry.EncryptedPassword);
                string? notes = null;
                if (entry.EncryptedNotes != null && entry.NotesIv != null)
                    notes = _crypto.DecryptString(entry.NotesIv, entry.EncryptedNotes);

                var tags = JsonSerializer.Deserialize<List<string>>(entry.Tags) ?? [];

                result.Add(new PasswordEntryUi
                {
                    Id = entry.Id,
                    Title = entry.Title,
                    ProviderId = entry.ProviderId,
                    Username = username,
                    Password = password,
                    Notes = notes,
                    WebsiteUrl = entry.WebsiteUrl,
                    Tags = tags,
                    CreatedAt = entry.CreatedAt,
                    UpdatedAt = entry.UpdatedAt
                });
            }
            catch { /* skip corrupted */ }
        }
        return result;
    }

    public async Task InsertAsync(string title, string providerId, string username, string password,
        string? notes, string? websiteUrl, List<string> tags)
    {
        var db = await OneAuthDatabase.GetConnectionAsync();
        var (userIv, userCipher) = _crypto.EncryptString(username);
        var (passIv, passCipher) = _crypto.EncryptString(password);
        byte[]? notesIv = null, notesCipher = null;
        if (!string.IsNullOrEmpty(notes))
        {
            (notesIv, notesCipher) = _crypto.EncryptString(notes);
        }

        await db.InsertAsync(new PasswordEntry
        {
            Title = title,
            ProviderId = providerId,
            EncryptedUsername = userCipher,
            UsernameIv = userIv,
            EncryptedPassword = passCipher,
            PasswordIv = passIv,
            EncryptedNotes = notesCipher,
            NotesIv = notesIv,
            WebsiteUrl = websiteUrl,
            Tags = JsonSerializer.Serialize(tags)
        });
    }

    public async Task UpdateAsync(string id, string title, string username, string password,
        string? notes, string? websiteUrl)
    {
        var db = await OneAuthDatabase.GetConnectionAsync();
        var entry = await db.Table<PasswordEntry>().Where(e => e.Id == id).FirstOrDefaultAsync();
        if (entry == null) return;

        var (userIv, userCipher) = _crypto.EncryptString(username);
        var (passIv, passCipher) = _crypto.EncryptString(password);
        byte[]? notesIv = null, notesCipher = null;
        if (!string.IsNullOrEmpty(notes))
            (notesIv, notesCipher) = _crypto.EncryptString(notes);

        entry.Title             = title;
        entry.EncryptedUsername = userCipher;
        entry.UsernameIv        = userIv;
        entry.EncryptedPassword = passCipher;
        entry.PasswordIv        = passIv;
        entry.EncryptedNotes    = notesCipher;
        entry.NotesIv           = notesIv;
        entry.WebsiteUrl        = websiteUrl;
        entry.UpdatedAt         = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();

        await db.UpdateAsync(entry);
    }

    public async Task DeleteAsync(string id)
    {
        var db = await OneAuthDatabase.GetConnectionAsync();
        await db.DeleteAsync<PasswordEntry>(id);
    }

    public async Task DeleteAllAsync()
    {
        var db = await OneAuthDatabase.GetConnectionAsync();
        await db.DeleteAllAsync<PasswordEntry>();
    }
}
