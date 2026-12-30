using Windows.UI;

namespace OneAuth.Models;

public enum ProviderCategory
{
    DevTools,
    Cloud,
    Social,
    Productivity,
    Finance,
    Ecommerce,
    Entertainment,
    Gaming,
    Travel,
    Other
}

public class Provider
{
    public string Id { get; set; }
    public string DisplayName { get; set; }
    public string WebsiteUrl { get; set; }
    public (byte R, byte G, byte B) BrandColor { get; set; }
    public ProviderCategory Category { get; set; }

    public Provider(string id, string displayName, string websiteUrl, (byte R, byte G, byte B) brandColor, ProviderCategory category)
    {
        Id = id;
        DisplayName = displayName;
        WebsiteUrl = websiteUrl;
        
        var (r, g, b) = brandColor;
        if ((r < 50 && g < 50 && b < 50) || (r > 200 && g > 200 && b > 200))
        {
            BrandColor = ProviderData.AvatarColor(displayName);
        }
        else
        {
            BrandColor = brandColor;
        }
        
        Category = category;
    }
}

public static class ProviderData
{
    public static readonly List<Provider> All = new()
    {
        // DEV TOOLS
        new("github",       "GitHub",        "https://github.com",              (0x24, 0x29, 0x2E), ProviderCategory.DevTools),
        new("gitlab",       "GitLab",        "https://gitlab.com",              (0xFC, 0x6D, 0x26), ProviderCategory.DevTools),
        new("bitbucket",    "Bitbucket",     "https://bitbucket.org",           (0x00, 0x52, 0xCC), ProviderCategory.DevTools),
        new("vercel",       "Vercel",        "https://vercel.com",              (0x00, 0x00, 0x00), ProviderCategory.DevTools),
        new("netlify",      "Netlify",       "https://netlify.com",             (0x00, 0xC7, 0xB7), ProviderCategory.DevTools),
        new("render",       "Render",        "https://render.com",              (0x46, 0xE3, 0xB7), ProviderCategory.DevTools),
        new("heroku",       "Heroku",        "https://heroku.com",              (0x43, 0x00, 0x98), ProviderCategory.DevTools),
        // CLOUD
        new("digitalocean", "DigitalOcean",  "https://digitalocean.com",        (0x00, 0x80, 0xFF), ProviderCategory.Cloud),
        new("cloudflare",   "Cloudflare",    "https://cloudflare.com",          (0xF3, 0x80, 0x20), ProviderCategory.Cloud),
        new("firebase",     "Firebase",      "https://firebase.google.com",     (0xFF, 0x98, 0x00), ProviderCategory.Cloud),
        new("mongodbatlas", "MongoDB Atlas", "https://cloud.mongodb.com",       (0x4D, 0xB3, 0x3D), ProviderCategory.Cloud),
        new("supabase",     "Supabase",      "https://supabase.com",            (0x3E, 0xCF, 0x8E), ProviderCategory.Cloud),
        // SOCIAL
        new("google",       "Google",        "https://accounts.google.com",     (238, 238, 238), ProviderCategory.Social),
        new("facebook",     "Facebook",      "https://facebook.com",            (0x18, 0x77, 0xF2), ProviderCategory.Social),
        new("instagram",    "Instagram",     "https://instagram.com",           (0xE1, 0x30, 0x6C), ProviderCategory.Social),
        new("twitter",      "X (Twitter)",   "https://x.com",                   (0x00, 0x00, 0x00), ProviderCategory.Social),
        new("linkedin",     "LinkedIn",      "https://linkedin.com",            (0x0A, 0x66, 0xC2), ProviderCategory.Social),
        new("reddit",       "Reddit",        "https://reddit.com",              (0xFF, 0x45, 0x00), ProviderCategory.Social),
        new("pinterest",    "Pinterest",     "https://pinterest.com",           (0xE6, 0x00, 0x23), ProviderCategory.Social),
        new("tiktok",       "TikTok",        "https://tiktok.com",              (0x01, 0x01, 0x01), ProviderCategory.Social),
        new("youtube",      "YouTube",       "https://youtube.com",             (0xFF, 0x00, 0x00), ProviderCategory.Social),
        new("twitch",       "Twitch",        "https://twitch.tv",               (0x91, 0x46, 0xFF), ProviderCategory.Entertainment),
        new("quora",        "Quora",         "https://quora.com",               (0xB9, 0x2B, 0x27), ProviderCategory.Social),
        new("medium",       "Medium",        "https://medium.com",              (0x00, 0x00, 0x00), ProviderCategory.Social),
        new("discord",      "Discord",       "https://discord.com",             (0x58, 0x65, 0xF2), ProviderCategory.Social),
        // PRODUCTIVITY
        new("microsoft",    "Microsoft",     "https://microsoft.com",           (0x00, 0xA4, 0xEF), ProviderCategory.Productivity),
        new("notion",       "Notion",        "https://notion.so",               (0x00, 0x00, 0x00), ProviderCategory.Productivity),
        new("slack",        "Slack",         "https://slack.com",               (0x4A, 0x15, 0x4B), ProviderCategory.Productivity),
        new("zoom",         "Zoom",          "https://zoom.us",                 (0x2D, 0x8C, 0xFF), ProviderCategory.Productivity),
        new("trello",       "Trello",        "https://trello.com",              (0x00, 0x52, 0xCC), ProviderCategory.Productivity),
        new("asana",        "Asana",         "https://asana.com",               (0xFC, 0x63, 0x6B), ProviderCategory.Productivity),
        new("clickup",      "ClickUp",       "https://clickup.com",             (0x7B, 0x68, 0xEE), ProviderCategory.Productivity),
        new("figma",        "Figma",         "https://figma.com",               (0xF2, 0x4E, 0x1E), ProviderCategory.Productivity),
        new("canva",        "Canva",         "https://canva.com",               (0x00, 0xC4, 0xCC), ProviderCategory.Productivity),
        new("adobe",        "Adobe",         "https://adobe.com",               (0xFF, 0x00, 0x00), ProviderCategory.Productivity),
        new("dropbox",      "Dropbox",       "https://dropbox.com",             (0x00, 0x61, 0xFF), ProviderCategory.Productivity),
        new("box",          "Box",           "https://box.com",                 (0x00, 0x61, 0xD5), ProviderCategory.Productivity),
        new("openai",       "OpenAI",        "https://openai.com",              (0x10, 0xA3, 0x7F), ProviderCategory.Productivity),
        // FINANCE
        new("paypal",       "PayPal",        "https://paypal.com",              (0x00, 0x30, 0x87), ProviderCategory.Finance),
        new("stripe",       "Stripe",        "https://stripe.com",              (0x63, 0x5B, 0xFF), ProviderCategory.Finance),
        new("amazon",       "Amazon",        "https://amazon.com",              (0xFF, 0x99, 0x00), ProviderCategory.Ecommerce),
        new("ebay",         "eBay",          "https://ebay.com",                (0x86, 0xB8, 0x17), ProviderCategory.Ecommerce),
        // ENTERTAINMENT / GAMING
        new("spotify",      "Spotify",       "https://spotify.com",             (0x1D, 0xB9, 0x54), ProviderCategory.Entertainment),
        new("netflix",      "Netflix",       "https://netflix.com",             (0xE5, 0x09, 0x14), ProviderCategory.Entertainment),
        new("steam",        "Steam",         "https://store.steampowered.com",  (0x1B, 0x28, 0x38), ProviderCategory.Gaming),
        new("epicgames",    "Epic Games",    "https://epicgames.com",           (0x31, 0x31, 0x31), ProviderCategory.Gaming),
        new("roblox",       "Roblox",        "https://roblox.com",              (0xE3, 0x0B, 0x00), ProviderCategory.Gaming),
        // TRAVEL
        new("airbnb",       "Airbnb",        "https://airbnb.com",              (0xFF, 0x5A, 0x5F), ProviderCategory.Travel),
        new("booking",      "Booking.com",   "https://booking.com",             (0x00, 0x35, 0x80), ProviderCategory.Travel),
        new("uber",         "Uber",          "https://uber.com",                (0x00, 0x00, 0x00), ProviderCategory.Travel),
        // OTHER
        new("other",        "Other",         "",                                (0x67, 0x50, 0xA4), ProviderCategory.Other),
    };

    public static Provider? FindById(string id) => All.Find(p => p.Id == id);

    public static string GetInitials(string name)
    {
        var words = name.Trim().Split(' ', StringSplitOptions.RemoveEmptyEntries);
        return words.Length >= 2
            ? $"{words[0][0]}{words[1][0]}".ToUpperInvariant()
            : words.Length == 1 && words[0].Length > 0
                ? words[0][..Math.Min(2, words[0].Length)].ToUpperInvariant()
                : "?";
    }

    private static int GetDeterministicHashCode(string str)
    {
        int hash = 0;
        unchecked
        {
            foreach (char c in str)
            {
                hash = 31 * hash + c;
            }
        }
        return hash;
    }

    /// <summary>Deterministic avatar background color from name hash</summary>
    public static (byte R, byte G, byte B) AvatarColor(string name)
    {
        var hash = GetDeterministicHashCode(name);
        var hue = (float)((hash & 0x7FFFFFFF) % 360);
        return HslToRgb(hue, 0.55f, 0.40f);
    }

    private static (byte R, byte G, byte B) HslToRgb(float h, float s, float l)
    {
        h /= 360f;
        float r, g, b;
        if (s == 0f) { r = g = b = l; }
        else
        {
            float q = l < 0.5f ? l * (1 + s) : l + s - l * s;
            float p = 2 * l - q;
            r = HueToRgb(p, q, h + 1f / 3);
            g = HueToRgb(p, q, h);
            b = HueToRgb(p, q, h - 1f / 3);
        }
        return ((byte)(r * 255), (byte)(g * 255), (byte)(b * 255));
    }

    private static float HueToRgb(float p, float q, float t)
    {
        if (t < 0) t += 1;
        if (t > 1) t -= 1;
        if (t < 1f / 6) return p + (q - p) * 6 * t;
        if (t < 1f / 2) return q;
        if (t < 2f / 3) return p + (q - p) * (2f / 3 - t) * 6;
        return p;
    }
}
