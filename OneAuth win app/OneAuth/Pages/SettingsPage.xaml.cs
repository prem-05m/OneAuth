using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using System.Text.Json;
using System;
using System.Linq;
using System.Threading.Tasks;

namespace OneAuth.Pages;

public sealed partial class SettingsPage : Page
{
    private bool _isInitializing = true;

    public SettingsPage()
    {
        this.InitializeComponent();
        
        InactivityToggle.IsOn = App.Settings.InactivityLockEnabled;
        InactivityTimePanel.Visibility = App.Settings.InactivityLockEnabled ? Visibility.Visible : Visibility.Collapsed;
        InactivityLockBorder.CornerRadius = App.Settings.InactivityLockEnabled ? new CornerRadius(20, 20, 4, 4) : new CornerRadius(20);
        
        foreach (ComboBoxItem item in InactivityCombo.Items)
        {
            if (item.Tag.ToString() == App.Settings.InactivitySeconds.ToString())
            {
                InactivityCombo.SelectedItem = item;
                break;
            }
        }

        foreach (ComboBoxItem item in ThemeCombo.Items)
        {
            if (item.Tag.ToString() == App.Settings.DarkTheme.ToString())
            {
                ThemeCombo.SelectedItem = item;
                break;
            }
        }
        
        _isInitializing = false;
    }

    private void InactivityToggle_Toggled(object sender, RoutedEventArgs e)
    {
        if (_isInitializing) return;
        App.Settings.InactivityLockEnabled = InactivityToggle.IsOn;
        InactivityTimePanel.Visibility = App.Settings.InactivityLockEnabled ? Visibility.Visible : Visibility.Collapsed;
        InactivityLockBorder.CornerRadius = App.Settings.InactivityLockEnabled ? new CornerRadius(20, 20, 4, 4) : new CornerRadius(20);
    }

    private void InactivityCombo_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        if (_isInitializing) return;
        if (InactivityCombo.SelectedItem is ComboBoxItem item && int.TryParse(item.Tag?.ToString(), out int seconds))
        {
            App.Settings.InactivitySeconds = seconds;
        }
    }

    private void ThemeCombo_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        if (_isInitializing) return;
        if (ThemeCombo.SelectedItem is ComboBoxItem item && int.TryParse(item.Tag?.ToString(), out int theme))
        {
            App.Settings.DarkTheme = theme;
        }
    }

    private async void Export_Click(object sender, RoutedEventArgs e) 
    { 
        try
        {
            var totpAccounts = await App.TotpRepository.GetAllAsync();
            var passwords = await App.PasswordRepository.GetAllAsync();

            var payload = new
            {
                version = 1,
                totpAccounts = totpAccounts.Select(a => new { a.Id, a.ProviderName, a.AccountName, a.Secret, a.Algorithm, a.Digits, a.Period }),
                passwords = passwords.Select(p => new { p.Id, p.Title, p.ProviderId, p.Username, p.Password, p.Notes, p.WebsiteUrl })
            };

            var json = JsonSerializer.Serialize(payload);
            
            var picker = new Windows.Storage.Pickers.FileSavePicker();
            var window = App.CurrentWindow;
            var hwnd = WinRT.Interop.WindowNative.GetWindowHandle(window);
            WinRT.Interop.InitializeWithWindow.Initialize(picker, hwnd);
            
            picker.SuggestedStartLocation = Windows.Storage.Pickers.PickerLocationId.DocumentsLibrary;
            picker.FileTypeChoices.Add("JSON File", new System.Collections.Generic.List<string>() { ".json" });
            picker.SuggestedFileName = "OneAuthBackup";

            Windows.Storage.StorageFile file = await picker.PickSaveFileAsync();
            if (file != null)
            {
                await Windows.Storage.FileIO.WriteTextAsync(file, json);
                await ShowMessageDialog("Backup Exported Successfully");
            }
        }
        catch (Exception ex)
        {
            await ShowMessageDialog($"Error exporting: {ex.Message}");
        }
    }

    private async void Import_Click(object sender, RoutedEventArgs e) 
    { 
        try
        {
            var picker = new Windows.Storage.Pickers.FileOpenPicker();
            var window = App.CurrentWindow;
            var hwnd = WinRT.Interop.WindowNative.GetWindowHandle(window);
            WinRT.Interop.InitializeWithWindow.Initialize(picker, hwnd);
            
            picker.ViewMode = Windows.Storage.Pickers.PickerViewMode.List;
            picker.SuggestedStartLocation = Windows.Storage.Pickers.PickerLocationId.DocumentsLibrary;
            picker.FileTypeFilter.Add(".json");

            Windows.Storage.StorageFile file = await picker.PickSingleFileAsync();
            if (file != null)
            {
                var content = await Windows.Storage.FileIO.ReadTextAsync(file);
                var options = new JsonSerializerOptions { PropertyNameCaseInsensitive = true };
                var backup = JsonSerializer.Deserialize<BackupPayload>(content, options);

                if (backup != null)
                {
                    if (backup.totpAccounts != null)
                    {
                        foreach (var a in backup.totpAccounts)
                        {
                            await App.TotpRepository.InsertAsync(a.ProviderName ?? "Unknown", a.AccountName ?? "Unknown", a.Secret ?? "", a.Algorithm ?? "SHA1", a.Digits == 0 ? 6 : a.Digits, a.Period == 0 ? 30 : a.Period);
                        }
                    }
                    if (backup.passwords != null)
                    {
                        foreach (var p in backup.passwords)
                        {
                            await App.PasswordRepository.InsertAsync(p.Title ?? "Unknown", p.ProviderId ?? "other", p.Username ?? "", p.Password ?? "", p.Notes, p.WebsiteUrl, new System.Collections.Generic.List<string>());
                        }
                    }
                    await ShowMessageDialog("Backup Imported Successfully.");
                }
                else
                {
                    await ShowMessageDialog("Invalid backup file format.");
                }
            }
        }
        catch (Exception ex)
        {
            await ShowMessageDialog($"Error importing: {ex.Message}");
        }
    }

    private async void ClearAuth_Click(object sender, RoutedEventArgs e) 
    {
        var dialog = new ContentDialog
        {
            Title = "Clear All Authenticator Accounts",
            Content = "Are you sure you want to permanently delete all authenticator accounts? This cannot be undone.",
            PrimaryButtonText = "Delete All",
            CloseButtonText = "Cancel",
            DefaultButton = ContentDialogButton.Close,
            XamlRoot = this.XamlRoot
        };

        if (await dialog.ShowAsync() == ContentDialogResult.Primary)
        {
            var accounts = await App.TotpRepository.GetAllAsync();
            foreach (var a in accounts) { await App.TotpRepository.DeleteAsync(a.Id); }
            await ShowMessageDialog("All authenticators cleared.");
        }
    }

    private async void ClearPass_Click(object sender, RoutedEventArgs e) 
    {
        var dialog = new ContentDialog
        {
            Title = "Clear All Passwords",
            Content = "Are you sure you want to permanently delete all saved passwords? This cannot be undone.",
            PrimaryButtonText = "Delete All",
            CloseButtonText = "Cancel",
            DefaultButton = ContentDialogButton.Close,
            XamlRoot = this.XamlRoot
        };

        if (await dialog.ShowAsync() == ContentDialogResult.Primary)
        {
            var pwds = await App.PasswordRepository.GetAllAsync();
            foreach (var p in pwds) { await App.PasswordRepository.DeleteAsync(p.Id); }
            await ShowMessageDialog("All passwords cleared.");
        }
    }

    private async void ChangePass_Click(object sender, RoutedEventArgs e) 
    {
        var dialog = new ContentDialog
        {
            Title = "Change Master Password",
            PrimaryButtonText = "Save",
            CloseButtonText = "Cancel",
            DefaultButton = ContentDialogButton.Primary,
            XamlRoot = this.XamlRoot
        };

        var panel = new StackPanel { Spacing = 10 };
        var currentPassBox = new PasswordBox { PlaceholderText = "Current password" };
        var newPassBox = new PasswordBox { PlaceholderText = "New password" };
        var confirmPassBox = new PasswordBox { PlaceholderText = "Confirm new password" };
        var errorText = new TextBlock { Foreground = new Microsoft.UI.Xaml.Media.SolidColorBrush(Microsoft.UI.Colors.Red), Visibility = Visibility.Collapsed };

        panel.Children.Add(currentPassBox);
        panel.Children.Add(newPassBox);
        panel.Children.Add(confirmPassBox);
        panel.Children.Add(errorText);

        dialog.Content = panel;

        dialog.Closing += (s, args) =>
        {
            if (args.Result == ContentDialogResult.Primary)
            {
                if (currentPassBox.Password != App.Settings.AppPassword)
                {
                    errorText.Text = "Current password is incorrect.";
                    errorText.Visibility = Visibility.Visible;
                    args.Cancel = true;
                    return;
                }
                if (string.IsNullOrEmpty(newPassBox.Password))
                {
                    errorText.Text = "New password cannot be empty.";
                    errorText.Visibility = Visibility.Visible;
                    args.Cancel = true;
                    return;
                }
                if (newPassBox.Password != confirmPassBox.Password)
                {
                    errorText.Text = "New passwords do not match.";
                    errorText.Visibility = Visibility.Visible;
                    args.Cancel = true;
                    return;
                }
            }
        };

        var result = await dialog.ShowAsync();
        if (result == ContentDialogResult.Primary)
        {
            App.Settings.AppPassword = newPassBox.Password;
            await ShowMessageDialog("Password changed successfully.");
        }
    }

    private async Task ShowMessageDialog(string message)
    {
        var dialog = new ContentDialog
        {
            Title = "Settings",
            Content = message,
            CloseButtonText = "OK",
            XamlRoot = this.XamlRoot
        };
        await dialog.ShowAsync();
    }
}

public class BackupPayload
{
    public int version { get; set; }
    public System.Collections.Generic.List<TotpBackupData>? totpAccounts { get; set; }
    public System.Collections.Generic.List<PasswordBackupData>? passwords { get; set; }
}

public class TotpBackupData
{
    public string ProviderName { get; set; } = "";
    public string AccountName { get; set; } = "";
    public string Secret { get; set; } = "";
    public string Algorithm { get; set; } = "SHA1";
    public int Digits { get; set; } = 6;
    public int Period { get; set; } = 30;
}

public class PasswordBackupData
{
    public string Title { get; set; } = "";
    public string ProviderId { get; set; } = "other";
    public string Username { get; set; } = "";
    public string Password { get; set; } = "";
    public string? Notes { get; set; }
    public string? WebsiteUrl { get; set; }
}