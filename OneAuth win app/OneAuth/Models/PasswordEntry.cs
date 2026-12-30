using SQLite;

namespace OneAuth.Models;

[Table("password_entries")]
public class PasswordEntry
{
    [PrimaryKey]
    public string Id { get; set; } = Guid.NewGuid().ToString();
    public string Title { get; set; } = "";
    public string ProviderId { get; set; } = "other";
    public byte[] EncryptedUsername { get; set; } = [];
    public byte[] UsernameIv { get; set; } = [];
    public byte[] EncryptedPassword { get; set; } = [];
    public byte[] PasswordIv { get; set; } = [];
    public byte[]? EncryptedNotes { get; set; }
    public byte[]? NotesIv { get; set; }
    public string? WebsiteUrl { get; set; }
    public string Tags { get; set; } = "[]";
    public long CreatedAt { get; set; } = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
    public long UpdatedAt { get; set; } = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
}

/// <summary>Decrypted ViewModel-friendly version</summary>
public class PasswordEntryUi
{
    public string Id { get; set; } = "";
    public string Title { get; set; } = "";
    public string ProviderId { get; set; } = "other";
    public string Username { get; set; } = "";
    public string Password { get; set; } = "";
    public string? Notes { get; set; }
    public string? WebsiteUrl { get; set; }
    public List<string> Tags { get; set; } = [];
    public long CreatedAt { get; set; }
    public long UpdatedAt { get; set; }
}
