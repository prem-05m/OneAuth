using System;
using System.Threading.Tasks;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Navigation;
using OneAuth.Security;

namespace OneAuth.Pages;

public sealed partial class LockPage : Page
{
    private MainWindow? _mainWindow;

    public LockPage() => InitializeComponent();

    private bool IsSetupMode => string.IsNullOrEmpty(App.Settings.AppPassword);

    protected override void OnNavigatedTo(NavigationEventArgs e)
    {
        _mainWindow = e.Parameter as MainWindow;
        UpdateUIMode();
    }

    private void UpdateUIMode()
    {
        if (IsSetupMode)
        {
            UnlockButtonText.Text = "Set Master Password";
            OverlayTitle.Text = "Create Master Password";
            OverlayDescription.Text = "Please set a secure master password to protect your vault.";
            OverlayActionButton.Content = "Save & Unlock";
            ForgotPasswordLink.Visibility = Visibility.Collapsed;
        }
        else
        {
            UnlockButtonText.Text = "Unlock Vault";
            OverlayTitle.Text = "Unlock Vault";
            OverlayDescription.Text = "Please enter your master password to unlock your vault.";
            OverlayActionButton.Content = "Unlock";
            ForgotPasswordLink.Visibility = Visibility.Visible;
        }
    }

    private void UnlockButton_Click(object sender, RoutedEventArgs e)
    {
        HideError();
        OverlayPasswordBox.Password = "";
        PasswordOverlay.Visibility = Visibility.Visible;
        OverlayPasswordBox.Focus(FocusState.Programmatic);
    }

    private void CancelOverlay_Click(object sender, RoutedEventArgs e)
    {
        PasswordOverlay.Visibility = Visibility.Collapsed;
    }

    private void OverlayPasswordBox_KeyDown(object sender, Microsoft.UI.Xaml.Input.KeyRoutedEventArgs e)
    {
        if (e.Key == Windows.System.VirtualKey.Enter)
        {
            UnlockOverlay_Click(sender, new RoutedEventArgs());
        }
    }

    private async void UnlockOverlay_Click(object sender, RoutedEventArgs e)
    {
        if (string.IsNullOrWhiteSpace(OverlayPasswordBox.Password))
        {
            ShowError("Password cannot be empty.");
            return;
        }

        PasswordOverlay.Visibility = Visibility.Collapsed;
        SetAuthenticating(true);
        
        await Task.Delay(400);

        if (IsSetupMode)
        {
            App.Settings.AppPassword = OverlayPasswordBox.Password;
            _mainWindow?.OnUnlocked();
        }
        else if (OverlayPasswordBox.Password == App.Settings.AppPassword)
        {
            _mainWindow?.OnUnlocked();
        }
        else
        {
            SetAuthenticating(false);
            ShowError("Incorrect password. Please try again.");
            PasswordOverlay.Visibility = Visibility.Visible;
            OverlayPasswordBox.Password = "";
        }
    }

    private void SetAuthenticating(bool value)
    {
        UnlockButton.IsEnabled = !value;
        AuthProgress.IsActive = value;
        AuthProgress.Visibility = value ? Visibility.Visible : Visibility.Collapsed;
    }

    private void ShowError(string message)
    {
        ErrorText.Text = message;
        ErrorBorder.Visibility = Visibility.Visible;
    }

    private void HideError() => ErrorBorder.Visibility = Visibility.Collapsed;

    private void ForgotPasswordLink_Click(object sender, RoutedEventArgs e)
    {
        ForgotPasswordOverlay.Visibility = Visibility.Visible;
    }

    private void CancelForgotPassword_Click(object sender, RoutedEventArgs e)
    {
        ForgotPasswordOverlay.Visibility = Visibility.Collapsed;
    }

    private async void AgreeAndProceed_Click(object sender, RoutedEventArgs e)
    {
        ForgotPasswordOverlay.Visibility = Visibility.Collapsed;
        SetAuthenticating(true);

        try
        {
            await OneAuth.Data.OneAuthDatabase.ResetDatabaseAsync();
            App.Settings.AppPassword = "";
            
            SetAuthenticating(false);
            UpdateUIMode();
        }
        catch (Exception ex)
        {
            SetAuthenticating(false);
            ShowError("Failed to clear data: " + ex.Message);
        }
    }
}
