using System;
using Microsoft.Data.Sqlite;
using System.Text;

class Program {
    static void Main() {
        var dbPath = "C:\\Users\\zzayi\\AppData\\Local\\OneAuth\\oneauth.db";
        using var conn = new SqliteConnection("Data Source=" + dbPath);
        conn.Open();
        var cmd = conn.CreateCommand();
        cmd.CommandText = "SELECT Id, ProviderName, EncryptedSecret FROM totp_accounts";
        using var reader = cmd.ExecuteReader();
        while (reader.Read()) {
            var id = reader.GetString(0);
            var provider = reader.GetString(1);
            var secretBase64 = Convert.ToBase64String((byte[])reader[2]);
            Console.WriteLine("ID: " + id + " Provider: " + provider + " Encrypted Length: " + ((byte[])reader[2]).Length);
        }
    }
}
