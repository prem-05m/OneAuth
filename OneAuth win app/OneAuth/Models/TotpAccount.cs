using SQLite;

namespace OneAuth.Models;

[Table("totp_accounts")]
public class TotpAccount
{
    [PrimaryKey]
    public string Id { get; set; } = Guid.NewGuid().ToString();
    public string ProviderName { get; set; } = "";
    public string AccountName { get; set; } = "";
    public byte[] EncryptedSecret { get; set; } = [];
    public byte[] SecretIv { get; set; } = [];
    public string Algorithm { get; set; } = "SHA1";
    public int Digits { get; set; } = 6;
    public long Period { get; set; } = 30;
    public int SortOrder { get; set; } = 0;
    public long CreatedAt { get; set; } = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
}

/// <summary>Decrypted ViewModel-friendly version</summary>
public class TotpAccountUi
{
    public string Id { get; set; } = "";
    public string ProviderName { get; set; } = "";
    public string AccountName { get; set; } = "";
    public string Secret { get; set; } = "";  // plain-text base32
    public string Algorithm { get; set; } = "SHA1";
    public int Digits { get; set; } = 6;
    public long Period { get; set; } = 30;
    public int SortOrder { get; set; } = 0;
}
