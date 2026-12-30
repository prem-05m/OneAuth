using System;
using Microsoft.Data.Sqlite;
using System.Text;

class Program {
    static void Main() {
        var dbPath = "d:\\OneAuth\\OneAuth win app\\OneAuth\\bin\\x64\\Debug\\net8.0-windows10.0.19041.0\\win-x64\\OneAuth.db";
        using var conn = new SqliteConnection("Data Source=" + dbPath);
        conn.Open();
        var cmd = conn.CreateCommand();
        cmd.CommandText = "SELECT Id, ProviderName, EncryptedSecret FROM TotpAccount";
        using var reader = cmd.ExecuteReader();
        while (reader.Read()) {
            var id = reader.GetString(0);
            var provider = reader.GetString(1);
            var encryptedBase64 = Convert.ToBase64String((byte[])reader[2]);
            Console.WriteLine("ID: " + id + " Provider: " + provider + " Encrypted Length: " + ((byte[])reader[2]).Length);
        }
    }
}
