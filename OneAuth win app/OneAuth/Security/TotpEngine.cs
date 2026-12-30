using System.Security.Cryptography;
using System.Text;

namespace OneAuth.Security;

/// <summary>
/// RFC 6238 TOTP + RFC 4226 HOTP — direct C# port of the Android TotpEngine.kt
/// </summary>
public static class TotpEngine
{
    /// <summary>Generate a TOTP code for the given Base32 secret.</summary>
    public static string GenerateTotp(string secret, long timeStep = 30, int digits = 6, string algorithm = "SHA1")
    {
        var secretBytes = DecodeBase32(secret);
        return GenerateTotpFromBytes(secretBytes, timeStep, digits, algorithm);
    }

    public static string GenerateTotpFromBytes(byte[] secret, long timeStep = 30, int digits = 6, string algorithm = "SHA1")
    {
        var timeCounter = DateTimeOffset.UtcNow.ToUnixTimeSeconds() / timeStep;
        return Hotp(secret, timeCounter, digits, algorithm);
    }

    /// <summary>RFC 4226 HOTP algorithm.</summary>
    private static string Hotp(byte[] key, long counter, int digits, string algorithm)
    {
        // Big-endian 8-byte counter
        var msg = new byte[8];
        var c = counter;
        for (int i = 7; i >= 0; i--)
        {
            msg[i] = (byte)(c & 0xFF);
            c >>= 8;
        }

        byte[] hash = algorithm.ToUpperInvariant() switch
        {
            "SHA256" => HMACSHA256.HashData(key, msg),
            "SHA512" => HMACSHA512.HashData(key, msg),
            _        => HMACSHA1.HashData(key, msg),
        };

        // Dynamic truncation
        int offset = hash[^1] & 0x0F;
        int binary = ((hash[offset]     & 0x7F) << 24) |
                     ((hash[offset + 1] & 0xFF) << 16) |
                     ((hash[offset + 2] & 0xFF) << 8)  |
                      (hash[offset + 3] & 0xFF);

        int otp = binary % (int)Math.Pow(10, digits);
        return otp.ToString().PadLeft(digits, '0');
    }

    /// <summary>Returns seconds remaining in the current time window.</summary>
    public static int GetSecondsRemaining(long timeStep = 30)
    {
        var epochSeconds = DateTimeOffset.UtcNow.ToUnixTimeSeconds();
        return (int)(timeStep - (epochSeconds % timeStep));
    }

    /// <summary>Returns timer progress 0..1 (1=full, 0=empty).</summary>
    public static float GetTimerProgress(long timeStep = 30)
    {
        return (float)GetSecondsRemaining(timeStep) / timeStep;
    }

    /// <summary>Decode a Base32 string to bytes (supports upper/lowercase, strips spaces and =).</summary>
    public static byte[] DecodeBase32(string input)
    {
        const string Base32Chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
        var cleaned = input.ToUpperInvariant().Replace(" ", "").Replace("=", "");

        int buffer = 0, bitsLeft = 0;
        var result = new List<byte>();

        foreach (char ch in cleaned)
        {
            int value = Base32Chars.IndexOf(ch);
            if (value < 0) continue;

            buffer = (buffer << 5) | value;
            bitsLeft += 5;

            if (bitsLeft >= 8)
            {
                bitsLeft -= 8;
                result.Add((byte)((buffer >> bitsLeft) & 0xFF));
            }
        }

        return [.. result];
    }

    /// <summary>Parse an otpauth:// URI into components.</summary>
    public static OtpAuthParams? ParseOtpAuthUri(string uri)
    {
        try
        {
            if (!Uri.TryCreate(uri, UriKind.Absolute, out var parsed)) return null;
            if (parsed.Scheme != "otpauth") return null;

            var host = parsed.Host;  // "totp" or "hotp"
            var labelRaw = Uri.UnescapeDataString(parsed.AbsolutePath.TrimStart('/'));

            var query = System.Web.HttpUtility.ParseQueryString(parsed.Query);
            var secret = query["secret"];
            if (string.IsNullOrEmpty(secret)) return null;

            var issuer = query["issuer"] ?? "";
            var algorithm = query["algorithm"] ?? "SHA1";
            var digits = int.TryParse(query["digits"], out var d) ? d : 6;
            var period = long.TryParse(query["period"], out var p) ? p : 30;

            // Label may be "issuer:account" or just "account"
            var parts = labelRaw.Split(':', 2);
            var accountName = parts.Length == 2 ? parts[1] : labelRaw;
            var providerName = parts.Length == 2 ? parts[0] : (!string.IsNullOrWhiteSpace(issuer) ? issuer : labelRaw);

            return new OtpAuthParams(
                Type: host,
                ProviderName: string.IsNullOrWhiteSpace(providerName) ? issuer : providerName,
                AccountName: accountName,
                Secret: secret,
                Algorithm: algorithm,
                Digits: digits,
                Period: period
            );
        }
        catch
        {
            return null;
        }
    }
}

public record OtpAuthParams(
    string Type,
    string ProviderName,
    string AccountName,
    string Secret,
    string Algorithm = "SHA1",
    int Digits = 6,
    long Period = 30
);
