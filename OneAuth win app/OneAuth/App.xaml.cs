using Microsoft.UI.Xaml;
using OneAuth.Data;
using OneAuth.Security;
using OneAuth.ViewModels;

namespace OneAuth;

public partial class App : Application
{
    public static CryptoManager CryptoManager { get; } = new();
    public static TotpRepository TotpRepository { get; private set; } = null!;
    public static PasswordRepository PasswordRepository { get; private set; } = null!;
    public static SettingsViewModel Settings { get; } = new();

    private Window? _window;

    public App()
    {
        this.UnhandledException += (s, e) => System.IO.File.WriteAllText("crash.log", e.Exception.ToString() + "\n" + e.Message);
        try { InitializeComponent(); } catch(System.Exception ex) { System.IO.File.WriteAllText("D:\\OneAuth\\crash_app.log", ex.ToString()); }
        TotpRepository = new TotpRepository(CryptoManager);
        PasswordRepository = new PasswordRepository(CryptoManager);
    }

    protected override void OnLaunched(LaunchActivatedEventArgs args)
    {
        _window = new MainWindow();

        // Apply theme from settings
        ApplyTheme();
        Settings.PropertyChanged += (_, e) =>
        {
            if (e.PropertyName == nameof(SettingsViewModel.DarkTheme))
                ApplyTheme();
        };

        _window.Activate();
    }

    private void ApplyTheme()
    {
        if (_window?.Content is FrameworkElement root)
        {
            root.RequestedTheme = Settings.DarkTheme switch
            {
                1 => ElementTheme.Light,
                2 => ElementTheme.Dark,
                _ => ElementTheme.Default
            };
        }
    }

    public static Window? CurrentWindow => ((App)Current)._window;
}


