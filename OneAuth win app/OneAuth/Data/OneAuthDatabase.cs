using SQLite;
using OneAuth.Models;

namespace OneAuth.Data;

public class OneAuthDatabase
{
    private static SQLiteAsyncConnection? _db;

    private static readonly string DbPath = Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
        "OneAuth", "oneauth.db");

    public static async Task<SQLiteAsyncConnection> GetConnectionAsync()
    {
        if (_db != null) return _db;

        Directory.CreateDirectory(Path.GetDirectoryName(DbPath)!);
        _db = new SQLiteAsyncConnection(DbPath, SQLiteOpenFlags.ReadWrite | SQLiteOpenFlags.Create | SQLiteOpenFlags.SharedCache);
        await _db.CreateTableAsync<TotpAccount>();
        await _db.CreateTableAsync<PasswordEntry>();
        return _db;
    }
    public static async Task ResetDatabaseAsync()
    {
        var db = await GetConnectionAsync();
        await db.DropTableAsync<TotpAccount>();
        await db.DropTableAsync<PasswordEntry>();
        await db.CreateTableAsync<TotpAccount>();
        await db.CreateTableAsync<PasswordEntry>();
    }
}
