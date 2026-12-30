using System.Security.Cryptography;
using System.Text;

namespace OneAuth.Security;

/// <summary>
/// AES-256-GCM encryption manager — C# port of Android CryptoManager.kt
/// Uses DPAPI (Windows Data Protection API) to protect the master key on disk.
/// </summary>
public class CryptoManager
{
    private static readonly string KeyFilePath = Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
        "OneAuth", "master.key");

    private static byte[]? _cachedKey;

    private byte[] GetOrCreateMasterKey()
    {
        if (_cachedKey != null) return _cachedKey;

        Directory.CreateDirectory(Path.GetDirectoryName(KeyFilePath)!);

        if (File.Exists(KeyFilePath))
        {
            var protected_ = File.ReadAllBytes(KeyFilePath);
            _cachedKey = System.Security.Cryptography.ProtectedData.Unprotect(protected_, null, System.Security.Cryptography.DataProtectionScope.CurrentUser);
        }
        else
        {
            var key = RandomNumberGenerator.GetBytes(32);
            var protected_ = System.Security.Cryptography.ProtectedData.Protect(key, null, System.Security.Cryptography.DataProtectionScope.CurrentUser);
            File.WriteAllBytes(KeyFilePath, protected_);
            _cachedKey = key;
        }

        return _cachedKey;
    }

    public (byte[] Iv, byte[] Ciphertext) Encrypt(byte[] plaintext)
    {
        var key = GetOrCreateMasterKey();
        var iv = RandomNumberGenerator.GetBytes(12);
        var ciphertext = new byte[plaintext.Length];
        var tag = new byte[16];

        using var aes = new AesGcm(key, 16);
        aes.Encrypt(iv, plaintext, ciphertext, tag);

        // Append GCM tag to ciphertext
        var result = new byte[ciphertext.Length + 16];
        ciphertext.CopyTo(result, 0);
        tag.CopyTo(result, ciphertext.Length);

        return (iv, result);
    }

    public byte[] Decrypt(byte[] iv, byte[] ciphertextWithTag)
    {
        var key = GetOrCreateMasterKey();
        var tagStart = ciphertextWithTag.Length - 16;
        var ciphertext = ciphertextWithTag[..tagStart];
        var tag = ciphertextWithTag[tagStart..];
        var plaintext = new byte[ciphertext.Length];

        using var aes = new AesGcm(key, 16);
        aes.Decrypt(iv, ciphertext, tag, plaintext);

        return plaintext;
    }

    public (byte[] Iv, byte[] Ciphertext) EncryptString(string plaintext)
        => Encrypt(Encoding.UTF8.GetBytes(plaintext));

    public string DecryptString(byte[] iv, byte[] ciphertextWithTag)
        => Encoding.UTF8.GetString(Decrypt(iv, ciphertextWithTag));

    // ── Password-based encryption for backup (same format as Android) ──────────

    /// <summary>
    /// Encrypt with password. Format: [4-byte magic][1-byte version][32-byte salt][12-byte iv][ciphertext+tag]
    /// </summary>
    public byte[] EncryptWithPassword(byte[] plaintext, char[] password)
    {
        var salt = RandomNumberGenerator.GetBytes(32);
        var key = DeriveKey(password, salt);
        var iv = RandomNumberGenerator.GetBytes(12);

        var ciphertext = new byte[plaintext.Length];
        var tag = new byte[16];
        using var aes = new AesGcm(key, 16);
        aes.Encrypt(iv, plaintext, ciphertext, tag);

        var magic = new byte[] { 0x4F, 0x41, 0x75, 0x74 }; // "OAut"
        var version = new byte[] { 0x01 };
        var result = new byte[4 + 1 + 32 + 12 + ciphertext.Length + 16];
        int offset = 0;
        magic.CopyTo(result, offset);    offset += 4;
        version.CopyTo(result, offset);  offset += 1;
        salt.CopyTo(result, offset);     offset += 32;
        iv.CopyTo(result, offset);       offset += 12;
        ciphertext.CopyTo(result, offset); offset += ciphertext.Length;
        tag.CopyTo(result, offset);
        return result;
    }

    public byte[] DecryptWithPassword(byte[] data, char[] password)
    {
        int offset = 5; // skip magic + version
        var salt = data[offset..(offset + 32)]; offset += 32;
        var iv = data[offset..(offset + 12)]; offset += 12;
        var ciphertextWithTag = data[offset..];
        var tagStart = ciphertextWithTag.Length - 16;
        var ciphertext = ciphertextWithTag[..tagStart];
        var tag = ciphertextWithTag[tagStart..];

        var key = DeriveKey(password, salt);
        var plaintext = new byte[ciphertext.Length];
        using var aes = new AesGcm(key, 16);
        aes.Decrypt(iv, ciphertext, tag, plaintext);
        return plaintext;
    }

    private static byte[] DeriveKey(char[] password, byte[] salt)
    {
        using var pbkdf2 = new Rfc2898DeriveBytes(
            new string(password),
            salt,
            iterations: 310_000,
            HashAlgorithmName.SHA256);
        return pbkdf2.GetBytes(32);
    }

    // ── Shared key encryption for LAN Sync (AES-256-GCM) ──────────

    public byte[] EncryptWithSharedKey(byte[] plaintext, byte[] sharedKey)
    {
        var iv = RandomNumberGenerator.GetBytes(12);
        var ciphertext = new byte[plaintext.Length];
        var tag = new byte[16];
        using var aes = new AesGcm(sharedKey, 16);
        aes.Encrypt(iv, plaintext, ciphertext, tag);

        var result = new byte[12 + ciphertext.Length + 16];
        int offset = 0;
        iv.CopyTo(result, offset);       offset += 12;
        ciphertext.CopyTo(result, offset); offset += ciphertext.Length;
        tag.CopyTo(result, offset);
        return result;
    }

    public byte[] DecryptWithSharedKey(byte[] data, byte[] sharedKey)
    {
        var iv = data[0..12];
        var ciphertextWithTag = data[12..];
        var tagStart = ciphertextWithTag.Length - 16;
        var ciphertext = ciphertextWithTag[..tagStart];
        var tag = ciphertextWithTag[tagStart..];

        var plaintext = new byte[ciphertext.Length];
        using var aes = new AesGcm(sharedKey, 16);
        aes.Decrypt(iv, ciphertext, tag, plaintext);
        return plaintext;
    }
}


