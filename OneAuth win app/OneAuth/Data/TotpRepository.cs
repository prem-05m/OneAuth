using OneAuth.Models;
using OneAuth.Security;
using SQLite;

namespace OneAuth.Data;

public class TotpRepository
{
    private readonly CryptoManager _crypto;

    public TotpRepository(CryptoManager crypto) => _crypto = crypto;

    public async Task<List<TotpAccountUi>> GetAllAsync()
    {
        var db = await OneAuthDatabase.GetConnectionAsync();
        var accounts = await db.Table<TotpAccount>().OrderBy(a => a.SortOrder).ToListAsync();
        var result = new List<TotpAccountUi>();
        foreach (var account in accounts)
        {
            try
            {
                var secret = _crypto.DecryptString(account.SecretIv, account.EncryptedSecret);
                result.Add(new TotpAccountUi
                {
                    Id = account.Id,
                    ProviderName = account.ProviderName,
                    AccountName = account.AccountName,
                    Secret = secret,
                    Algorithm = account.Algorithm,
                    Digits = account.Digits,
                    Period = account.Period,
                    SortOrder = account.SortOrder
                });
            }
            catch { /* skip corrupted entries */ }
        }
        return result;
    }

    public async Task InsertAsync(string providerName, string accountName, string secret,
        string algorithm, int digits, long period)
    {
        var db = await OneAuthDatabase.GetConnectionAsync();
        var (iv, ciphertext) = _crypto.EncryptString(secret);
        var count = await db.Table<TotpAccount>().CountAsync();
        await db.InsertAsync(new TotpAccount
        {
            ProviderName = providerName,
            AccountName = accountName,
            EncryptedSecret = ciphertext,
            SecretIv = iv,
            Algorithm = algorithm,
            Digits = digits,
            Period = period,
            SortOrder = count
        });
    }

    public async Task UpdateAsync(string id, string providerName, string accountName)
    {
        var db = await OneAuthDatabase.GetConnectionAsync();
        var account = await db.Table<TotpAccount>().Where(a => a.Id == id).FirstOrDefaultAsync();
        if (account == null) return;
        account.ProviderName = providerName;
        account.AccountName  = accountName;
        await db.UpdateAsync(account);
    }

    public async Task DeleteAsync(string id)
    {
        var db = await OneAuthDatabase.GetConnectionAsync();
        await db.DeleteAsync<TotpAccount>(id);
    }

    public async Task DeleteAllAsync()
    {
        var db = await OneAuthDatabase.GetConnectionAsync();
        await db.DeleteAllAsync<TotpAccount>();
    }
}
