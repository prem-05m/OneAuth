using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using Windows.Storage;

namespace OneAuth.ViewModels;

public partial class SettingsViewModel : ObservableObject
{
    private readonly System.Collections.Generic.Dictionary<string, object> _localSettings = new();
    private readonly string _settingsPath = System.IO.Path.Combine(System.Environment.GetFolderPath(System.Environment.SpecialFolder.LocalApplicationData), "OneAuth", "settings.json");

    [ObservableProperty] private bool _biometricEnabled;
    [ObservableProperty] private bool _autoClearClipboard;
    [ObservableProperty] private int _autoClearSeconds = 30;
    [ObservableProperty] private int _lockAfterSeconds = 0;
    [ObservableProperty] private bool _inactivityLockEnabled;
    [ObservableProperty] private int _inactivitySeconds = 60;
    [ObservableProperty] private int _darkTheme = 0; // 0=system, 1=light, 2=dark
    [ObservableProperty] private string _appPassword = "";

    public SettingsViewModel()
    {
        Load();
    }

    private void Load()
    {
        if (System.IO.File.Exists(_settingsPath))
        {
            try
            {
                var json = System.IO.File.ReadAllText(_settingsPath);
                var dict = System.Text.Json.JsonSerializer.Deserialize<System.Collections.Generic.Dictionary<string, System.Text.Json.JsonElement>>(json);
                if (dict != null)
                {
                    foreach (var kvp in dict)
                    {
                        if (kvp.Value.ValueKind == System.Text.Json.JsonValueKind.True || kvp.Value.ValueKind == System.Text.Json.JsonValueKind.False)
                            _localSettings[kvp.Key] = kvp.Value.GetBoolean();
                        else if (kvp.Value.ValueKind == System.Text.Json.JsonValueKind.Number)
                            _localSettings[kvp.Key] = kvp.Value.GetInt32();
                        else
                            _localSettings[kvp.Key] = kvp.Value.GetString()!;
                    }
                }
            }
            catch { }
        }

        BiometricEnabled         = GetBool("biometricEnabled", true);
        AutoClearClipboard       = GetBool("autoClearClipboard", false);
        AutoClearSeconds         = GetInt("autoClearSeconds", 30);
        LockAfterSeconds         = GetInt("lockAfterSeconds", 0);
        InactivityLockEnabled    = GetBool("inactivityLockEnabled", false);
        InactivitySeconds        = GetInt("inactivitySeconds", 60);
        DarkTheme                = GetInt("darkTheme", 0);
        AppPassword              = GetString("appPassword", "");
    }

    partial void OnBiometricEnabledChanged(bool value)        => Set("biometricEnabled", value);
    partial void OnAutoClearClipboardChanged(bool value)      => Set("autoClearClipboard", value);
    partial void OnAutoClearSecondsChanged(int value)         => Set("autoClearSeconds", value);
    partial void OnLockAfterSecondsChanged(int value)         => Set("lockAfterSeconds", value);
    partial void OnInactivityLockEnabledChanged(bool value)   => Set("inactivityLockEnabled", value);
    partial void OnInactivitySecondsChanged(int value)        => Set("inactivitySeconds", value);
    partial void OnDarkThemeChanged(int value)                => Set("darkTheme", value);
    partial void OnAppPasswordChanged(string value)           => Set("appPassword", value);

    private bool GetBool(string key, bool def) =>
        _localSettings.TryGetValue(key, out var v) && v is bool b ? b : def;

    private int GetInt(string key, int def) =>
        _localSettings.TryGetValue(key, out var v) && v is int i ? i : def;

    private string GetString(string key, string def) =>
        _localSettings.TryGetValue(key, out var v) && v is string s ? s : def;

    private void Set(string key, object value)
    {
        _localSettings[key] = value;
        try
        {
            var json = System.Text.Json.JsonSerializer.Serialize(_localSettings);
            System.IO.File.WriteAllText(_settingsPath, json);
        }
        catch { }
    }
}

