using Microsoft.UI.Dispatching;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Navigation;
using OneAuth.Dialogs;
using OneAuth.Models;
using OneAuth.Security;
using OneAuth.ViewModels;

namespace OneAuth.Pages;

public sealed partial class PasswordsPage : Page
{
    private PasswordViewModel? _vm;

    public PasswordsPage() => InitializeComponent();

    protected override async void OnNavigatedTo(NavigationEventArgs e)
    {
        _vm = new PasswordViewModel(App.PasswordRepository, DispatcherQueue.GetForCurrentThread());
        _vm.PropertyChanged += Vm_PropertyChanged;
        Services.LocalSyncServer.SyncCompleted += LocalSyncServer_SyncCompleted;
        await _vm.LoadAsync();
        UpdateUI();
        
        InitializeProviderStrip();
        PassPasswordBox.PasswordChanged += PassPasswordBox_PasswordChanged;
        PassTextBox.TextChanged += PassTextBox_TextChanged;
    }

    protected override void OnNavigatedFrom(NavigationEventArgs e)
    {
        base.OnNavigatedFrom(e);
        if (_vm != null)
        {
            _vm.PropertyChanged -= Vm_PropertyChanged;
        }
        Services.LocalSyncServer.SyncCompleted -= LocalSyncServer_SyncCompleted;
    }

    private void LocalSyncServer_SyncCompleted()
    {
        DispatcherQueue.TryEnqueue(async () =>
        {
            if (_vm != null)
            {
                await _vm.LoadAsync();
                UpdateUI();
            }
        });
    }

    private Provider? _selectedProvider;

    private void InitializeProviderStrip()
    {
        ProviderStrip.Children.Clear();
        foreach (var p in ProviderData.All)
        {
            var (r, g, b) = p.BrandColor;
            var chip = new Border
            {
                Background = (Microsoft.UI.Xaml.Media.Brush)Application.Current.Resources["CardSurfaceBrush"],
                CornerRadius = new CornerRadius(16),
                Padding = new Thickness(12, 10, 16, 10),
                BorderThickness = new Thickness(1),
                BorderBrush = (Microsoft.UI.Xaml.Media.Brush)Application.Current.Resources["CardBorderBrush"],
                Tag = p
            };
            var chipRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 10 };
            var brandColorBrush = new Microsoft.UI.Xaml.Media.SolidColorBrush(Windows.UI.Color.FromArgb(255, r, g, b));
            var transparentBrandBrush = new Microsoft.UI.Xaml.Media.SolidColorBrush(Windows.UI.Color.FromArgb((byte)(255 * 0.15), r, g, b));

            // Fallback initials text
            var fallbackText = new TextBlock
            {
                Text = ProviderData.GetInitials(p.DisplayName),
                FontSize = 11,
                FontWeight = Microsoft.UI.Text.FontWeights.Bold,
                Foreground = new Microsoft.UI.Xaml.Media.SolidColorBrush(Microsoft.UI.Colors.White),
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center
            };

            // Overlay grid: fallback behind, image on top
            var avatarGrid = new Grid { Width = 28, Height = 28 };
            avatarGrid.Children.Add(fallbackText);

            var imagePath = System.IO.Path.Combine(System.AppContext.BaseDirectory, "Assets", "Providers", $"{p.Id}.svg");
            if (p.Id != "other" && System.IO.File.Exists(imagePath))
            {
                var img = new Image
                {
                    Width = 16, Height = 16,
                    HorizontalAlignment = HorizontalAlignment.Center,
                    VerticalAlignment = VerticalAlignment.Center,
                    Opacity = 0
                };
                var bmp = new Microsoft.UI.Xaml.Media.Imaging.SvgImageSource();
                bmp.RasterizePixelWidth = 32;
                bmp.RasterizePixelHeight = 32;
                bmp.Opened += (s, ev) =>
                {
                    img.Opacity = 1;
                    fallbackText.Opacity = 0;
                };
                bmp.UriSource = new System.Uri(imagePath);
                img.Source = bmp;
                avatarGrid.Children.Add(img);
            }

            var avatar = new Border
            {
                Width = 28, Height = 28,
                CornerRadius = new CornerRadius(14),
                Background = brandColorBrush,
                Child = avatarGrid
            };

            chipRow.Children.Add(avatar);
            chipRow.Children.Add(new TextBlock
            {
                Text = p.DisplayName,
                FontSize = 13,
                FontWeight = Microsoft.UI.Text.FontWeights.SemiBold,
                Foreground = (Microsoft.UI.Xaml.Media.Brush)Application.Current.Resources["TextPrimaryBrush"],
                VerticalAlignment = VerticalAlignment.Center
            });
            chip.Child = chipRow;
            chip.PointerPressed += (s, ev) => SelectProvider(p, chip);
            ProviderStrip.Children.Add(chip);
        }
    }

    private void SelectProvider(Provider p, Border selectedChip)
    {
        _selectedProvider = p;
        foreach (Border border in ProviderStrip.Children)
        {
            border.Background = (Microsoft.UI.Xaml.Media.Brush)Application.Current.Resources["CardSurfaceBrush"];
            border.BorderBrush = (Microsoft.UI.Xaml.Media.Brush)Application.Current.Resources["CardBorderBrush"];
            border.BorderThickness = new Thickness(1);
        }
        selectedChip.Background = (Microsoft.UI.Xaml.Media.Brush)Application.Current.Resources["AppBackgroundBrush"];
        selectedChip.BorderBrush = (Microsoft.UI.Xaml.Media.Brush)Application.Current.Resources["BrandPrimaryBrush"];
        selectedChip.BorderThickness = new Thickness(1);

        // Fill Title
        PassTitleBox.Text = p.DisplayName;

        // Show Logo
        PassTitleAvatarBorder.Visibility = Visibility.Visible;
        var (r, g, b) = p.BrandColor;
        PassTitleAvatarBorder.Background = new Microsoft.UI.Xaml.Media.SolidColorBrush(Windows.UI.Color.FromArgb(255, r, g, b));
        PassTitleAvatarInitials.Text = ProviderData.GetInitials(p.DisplayName);
        PassTitleAvatarInitials.Foreground = new Microsoft.UI.Xaml.Media.SolidColorBrush(Microsoft.UI.Colors.White);
        PassTitleAvatarImage.Opacity = 0;
        PassTitleAvatarInitials.Opacity = 1;

        var passImagePath = System.IO.Path.Combine(System.AppContext.BaseDirectory, "Assets", "Providers", $"{p.Id}.svg");
        if (p.Id != "other" && System.IO.File.Exists(passImagePath))
        {
            var bmp = new Microsoft.UI.Xaml.Media.Imaging.SvgImageSource();
            bmp.RasterizePixelWidth = 32;
            bmp.RasterizePixelHeight = 32;
            bmp.Opened += (s, ev) =>
            {
                PassTitleAvatarImage.Opacity = 1;
                PassTitleAvatarInitials.Opacity = 0;
            };
            bmp.UriSource = new System.Uri(passImagePath);
            PassTitleAvatarImage.Source = bmp;
        }
    }

    private void Vm_PropertyChanged(object? sender, System.ComponentModel.PropertyChangedEventArgs e)
    {
        if (e.PropertyName is nameof(PasswordViewModel.Entries) or nameof(PasswordViewModel.IsLoading))
            UpdateUI();

        if (e.PropertyName == nameof(PasswordViewModel.SnackbarMessage) && _vm?.SnackbarMessage != null)
        {
            _ = ShowToastAsync(_vm.SnackbarMessage);
            _vm.SnackbarMessage = null;
        }
    }

    private void UpdateUI()
    {
        if (_vm == null) return;
        LoadingRing.Visibility = _vm.IsLoading ? Visibility.Visible : Visibility.Collapsed;
        if (!_vm.IsLoading)
        {
            PasswordList.ItemsSource = _vm.Entries;
            MainScroll.Visibility = _vm.Entries.Count > 0 ? Visibility.Visible : Visibility.Collapsed;
            EmptyState.Visibility = _vm.Entries.Count == 0 ? Visibility.Visible : Visibility.Collapsed;
        }
    }

    public void TriggerAdd()
    {
        PassTitleBox.Text = "";
        PassUsernameBox.Text = "";
        PassPasswordBox.Password = "";
        PassTextBox.Text = "";
        PassTitleAvatarBorder.Visibility = Visibility.Collapsed;
        _passVisibleAdd = false;
        PassTextBox.Visibility = Visibility.Collapsed;
        PassPasswordBox.Visibility = Visibility.Visible;
        PassToggleEyeIcon.Visibility = Visibility.Visible;
        PassToggleEyeOffIcon.Visibility = Visibility.Collapsed;

        _selectedProvider = null;
        foreach (Border b in ProviderStrip.Children)
        {
            b.Background = (Microsoft.UI.Xaml.Media.Brush)Application.Current.Resources["CardSurfaceBrush"];
            b.BorderBrush = (Microsoft.UI.Xaml.Media.Brush)Application.Current.Resources["CardBorderBrush"];
            b.BorderThickness = new Thickness(1);
        }
        UpdateStrengthIndicator(0);
        MainScroll.Visibility = Visibility.Collapsed;
        EmptyState.Visibility = Visibility.Collapsed;
        AddPasswordOverlay.Visibility = Visibility.Visible;
    }

    private void PassPasswordBox_PasswordChanged(object sender, RoutedEventArgs e)
    {
        if (!_passVisibleAdd)
        {
            var pwd = PassPasswordBox.Password ?? "";
            UpdateStrengthIndicator(CalculateStrength(pwd));
        }
    }
    
    private void PassTextBox_TextChanged(object sender, TextChangedEventArgs e)
    {
        if (_passVisibleAdd)
        {
            var pwd = PassTextBox.Text ?? "";
            UpdateStrengthIndicator(CalculateStrength(pwd));
        }
    }

    private void ProviderScrollViewer_PointerWheelChanged(object sender, Microsoft.UI.Xaml.Input.PointerRoutedEventArgs e)
    {
        var scrollViewer = sender as ScrollViewer;
        var pointerPoint = e.GetCurrentPoint(scrollViewer);
        var delta = pointerPoint.Properties.MouseWheelDelta;

        if (scrollViewer != null && delta != 0)
        {
            double newOffset = scrollViewer.HorizontalOffset - (delta * 0.5);
            newOffset = System.Math.Max(0, System.Math.Min(newOffset, scrollViewer.ScrollableWidth));
            scrollViewer.ChangeView(newOffset, null, null, true);
            e.Handled = true;
        }
    }

    private bool _passVisibleAdd = false;
    private void PassToggleBtn_Click(object sender, RoutedEventArgs e)
    {
        _passVisibleAdd = !_passVisibleAdd;
        if (_passVisibleAdd)
        {
            PassTextBox.Text = PassPasswordBox.Password;
            PassTextBox.Visibility = Visibility.Visible;
            PassPasswordBox.Visibility = Visibility.Collapsed;
            PassToggleEyeIcon.Visibility = Visibility.Collapsed;
            PassToggleEyeOffIcon.Visibility = Visibility.Visible;
            PassToggleEyeOffIcon.Foreground = (Microsoft.UI.Xaml.Media.Brush)Application.Current.Resources["BrandPrimaryBrush"];
        }
        else
        {
            PassPasswordBox.Password = PassTextBox.Text;
            PassPasswordBox.Visibility = Visibility.Visible;
            PassTextBox.Visibility = Visibility.Collapsed;
            PassToggleEyeIcon.Visibility = Visibility.Visible;
        PassToggleEyeOffIcon.Visibility = Visibility.Collapsed;
        }
    }

    private int CalculateStrength(string password)
    {
        if (string.IsNullOrEmpty(password)) return 0;
        int score = 0;
        if (password.Length >= 8) score += 20;
        if (password.Length >= 12) score += 20;
        if (System.Text.RegularExpressions.Regex.IsMatch(password, "[a-z]")) score += 15;
        if (System.Text.RegularExpressions.Regex.IsMatch(password, "[A-Z]")) score += 15;
        if (System.Text.RegularExpressions.Regex.IsMatch(password, "[0-9]")) score += 15;
        if (System.Text.RegularExpressions.Regex.IsMatch(password, "[^a-zA-Z0-9]")) score += 15;
        return System.Math.Min(100, score);
    }

    private void UpdateStrengthIndicator(int score)
    {
        PassStrengthBar.Value = score;
        if (score < 40)
        {
            PassStrengthBar.Foreground = new Microsoft.UI.Xaml.Media.SolidColorBrush(Windows.UI.Color.FromArgb(255, 217, 48, 37));
        }
        else if (score < 80)
        {
            PassStrengthBar.Foreground = new Microsoft.UI.Xaml.Media.SolidColorBrush(Windows.UI.Color.FromArgb(255, 242, 153, 0));
        }
        else
        {
            PassStrengthBar.Foreground = new Microsoft.UI.Xaml.Media.SolidColorBrush(Windows.UI.Color.FromArgb(255, 15, 157, 88));
        }
    }

    private void CancelAddPassOverlay_Click(object sender, RoutedEventArgs e)
    {
        AddPasswordOverlay.Visibility = Visibility.Collapsed;
        UpdateUI();
    }

    private async void AddPassOverlay_Click(object sender, RoutedEventArgs e)
    {
        var title = PassTitleBox.Text.Trim();
        var pwd = _passVisibleAdd ? PassTextBox.Text : (PassPasswordBox.Password ?? "");

        if (string.IsNullOrEmpty(title) || string.IsNullOrEmpty(pwd))
        {
            _ = ShowToastAsync("Title and Password are required.");
            return;
        }

        var providerId = _selectedProvider?.Id ?? "unknown";
        var args = new AddPasswordArgs(
            title,
            providerId,
            PassUsernameBox.Text.Trim(),
            pwd,
            "", // empty notes
            null,
            new System.Collections.Generic.List<string>()
        );

        await _vm!.AddPasswordEntryAsync(args);
        AddPasswordOverlay.Visibility = Visibility.Collapsed;
        UpdateUI();
    }

    private async void PasswordCard_Click(object sender, PasswordEntryUi entry)
    {
        // Windows Hello re-auth before showing password
        var ok = await WindowsHelloHelper.RequestVerificationAsync("Unlock Password");
        if (!ok) return;

        var dlg = new PasswordDetailDialog(entry);
        dlg.XamlRoot = XamlRoot;
        dlg.DeleteRequested += async (_, id) =>
        {
            await _vm!.DeleteEntryAsync(id);
            dlg.Hide();
        };
        dlg.CopyPasswordRequested += (_, _) =>
        {
            CopyToClipboard(entry.Password);
            _ = ShowToastAsync("Password copied!");
            if (App.Settings.AutoClearClipboard)
                _ = AutoClearClipboardAsync(App.Settings.AutoClearSeconds);
        };
        dlg.CopyUsernameRequested += (_, _) =>
        {
            CopyToClipboard(entry.Username);
            _ = ShowToastAsync("Username copied!");
        };
        await dlg.ShowAsync();
    }

    private void PasswordCard_CopyClick(object sender, PasswordEntryUi entry)
    {
        _ = ShowToastAsync("Password copied!");
        if (App.Settings.AutoClearClipboard)
            _ = AutoClearClipboardAsync(App.Settings.AutoClearSeconds);
    }

    private PasswordEntryUi? _editingEntry;
    private bool _editPassVisible = false;

    private void PasswordCard_RightClick(object sender, PasswordEntryUi entry)
    {
        var flyout = new MenuFlyout();

        // Copy Password
        var copyPassItem = new MenuFlyoutItem
        {
            Text = "Copy Password",
            Icon = new FontIcon { Glyph = "\uE8C8", FontFamily = new Microsoft.UI.Xaml.Media.FontFamily("Segoe MDL2 Assets") }
        };
        copyPassItem.Click += (_, _) =>
        {
            CopyToClipboard(entry.Password);
            _ = ShowToastAsync("Password copied!");
            if (App.Settings.AutoClearClipboard)
                _ = AutoClearClipboardAsync(App.Settings.AutoClearSeconds);
        };

        // Edit
        var editItem = new MenuFlyoutItem
        {
            Text = "Edit",
            Icon = new FontIcon { Glyph = "\uE70F", FontFamily = new Microsoft.UI.Xaml.Media.FontFamily("Segoe MDL2 Assets") }
        };
        editItem.Click += (_, _) => OpenEditPasswordOverlay(entry);

        // Delete
        var deleteItem = new MenuFlyoutItem
        {
            Text = "Delete",
            Icon = new FontIcon { Glyph = "\uE74D", FontFamily = new Microsoft.UI.Xaml.Media.FontFamily("Segoe MDL2 Assets") },
            Foreground = new Microsoft.UI.Xaml.Media.SolidColorBrush(Windows.UI.Color.FromArgb(255, 217, 48, 37))
        };
        deleteItem.Click += (_, _) => _ = ConfirmDeletePassAsync(entry);

        flyout.Items.Add(copyPassItem);
        flyout.Items.Add(new MenuFlyoutSeparator());
        flyout.Items.Add(editItem);
        flyout.Items.Add(deleteItem);

        if (sender is PasswordCardControl ctrl)
            flyout.ShowAt(ctrl);
        else if (sender is FrameworkElement fe)
            flyout.ShowAt(fe);
    }

    private void OpenEditPasswordOverlay(PasswordEntryUi entry)
    {
        _editingEntry = entry;
        _editPassVisible = false;

        EditPassTitleBox.Text    = entry.Title;
        EditPassUsernameBox.Text = entry.Username;

        // Reset password visibility
        EditPassPasswordBox.Password = entry.Password;
        EditPassTextBox.Text = "";
        EditPassPasswordBox.Visibility = Visibility.Visible;
        EditPassTextBox.Visibility     = Visibility.Collapsed;
        EditPassToggleEyeIcon.Visibility = Visibility.Visible;
        EditPassToggleEyeOffIcon.Visibility = Visibility.Collapsed;

        MainScroll.Visibility = Visibility.Collapsed;
        EmptyState.Visibility = Visibility.Collapsed;
        EditPasswordOverlay.Visibility = Visibility.Visible;
    }

    private async Task ConfirmDeletePassAsync(PasswordEntryUi entry)
    {
        await Task.Delay(200); // let flyout close
        var confirm = new ContentDialog
        {
            Title = "Delete Entry",
            Content = $"Delete \"{entry.Title}\"? This cannot be undone.",
            PrimaryButtonText = "Delete",
            CloseButtonText = "Cancel",
            XamlRoot = XamlRoot,
            DefaultButton = ContentDialogButton.Close
        };
        if (await confirm.ShowAsync() == ContentDialogResult.Primary)
            await _vm!.DeleteEntryAsync(entry.Id);
    }

    private void EditPassToggleBtn_Click(object sender, RoutedEventArgs e)
    {
        _editPassVisible = !_editPassVisible;
        if (_editPassVisible)
        {
            EditPassTextBox.Text = EditPassPasswordBox.Password;
            EditPassTextBox.Visibility     = Visibility.Visible;
            EditPassPasswordBox.Visibility = Visibility.Collapsed;
            EditPassToggleEyeIcon.Visibility = Visibility.Collapsed;
            EditPassToggleEyeOffIcon.Visibility = Visibility.Visible;
            EditPassToggleEyeOffIcon.Foreground = (Microsoft.UI.Xaml.Media.Brush)Application.Current.Resources["BrandPrimaryBrush"];
        }
        else
        {
            EditPassPasswordBox.Password   = EditPassTextBox.Text;
            EditPassPasswordBox.Visibility = Visibility.Visible;
            EditPassTextBox.Visibility     = Visibility.Collapsed;
            EditPassToggleEyeIcon.Visibility = Visibility.Visible;
        EditPassToggleEyeOffIcon.Visibility = Visibility.Collapsed;
        }
    }

    private void CancelEditPass_Click(object sender, RoutedEventArgs e)
    {
        EditPasswordOverlay.Visibility = Visibility.Collapsed;
        _editingEntry = null;
        UpdateUI();
    }

    private async void SaveEditPass_Click(object sender, RoutedEventArgs e)
    {
        if (_editingEntry == null) return;
        var title = EditPassTitleBox.Text.Trim();
        var pwd   = _editPassVisible ? EditPassTextBox.Text : (EditPassPasswordBox.Password ?? "");

        if (string.IsNullOrEmpty(title) || string.IsNullOrEmpty(pwd))
        {
            _ = ShowToastAsync("Title and Password are required.");
            return;
        }

        await _vm!.UpdateEntryAsync(
            _editingEntry.Id,
            title,
            EditPassUsernameBox.Text.Trim(),
            pwd,
            "", // empty notes
            null);

        EditPasswordOverlay.Visibility = Visibility.Collapsed;
        _editingEntry = null;
        UpdateUI();
    }

    private static void CopyToClipboard(string text)
    {
        var pkg = new Windows.ApplicationModel.DataTransfer.DataPackage();
        pkg.SetText(text);
        Windows.ApplicationModel.DataTransfer.Clipboard.SetContent(pkg);
    }

    private static async Task AutoClearClipboardAsync(int seconds)
    {
        await Task.Delay(seconds * 1000);
        var pkg = new Windows.ApplicationModel.DataTransfer.DataPackage();
        pkg.SetText("");
        Windows.ApplicationModel.DataTransfer.Clipboard.SetContent(pkg);
    }

    private async Task ShowToastAsync(string message)
    {
        if (App.CurrentWindow is MainWindow mw)
            await mw.ShowToastAsync(message);
    }

    private bool _isDraggingProviderScroll = false;
    private double _startDragX;
    private double _startScrollOffset;

    private void ProviderScrollViewer_PointerPressed(object sender, Microsoft.UI.Xaml.Input.PointerRoutedEventArgs e)
    {
        var point = e.GetCurrentPoint(ProviderScrollViewer);
        if (point.Properties.IsLeftButtonPressed)
        {
            _isDraggingProviderScroll = true;
            _startDragX = point.Position.X;
            _startScrollOffset = ProviderScrollViewer.HorizontalOffset;
            ProviderScrollViewer.CapturePointer(e.Pointer);
        }
    }

    private void ProviderScrollViewer_PointerMoved(object sender, Microsoft.UI.Xaml.Input.PointerRoutedEventArgs e)
    {
        if (_isDraggingProviderScroll)
        {
            var point = e.GetCurrentPoint(ProviderScrollViewer);
            double deltaX = point.Position.X - _startDragX;
            ProviderScrollViewer.ChangeView(_startScrollOffset - deltaX, null, null);
        }
    }

    private void ProviderScrollViewer_PointerReleased(object sender, Microsoft.UI.Xaml.Input.PointerRoutedEventArgs e)
    {
        if (_isDraggingProviderScroll)
        {
            _isDraggingProviderScroll = false;
            ProviderScrollViewer.ReleasePointerCapture(e.Pointer);
        }
    }

    private void ProviderScrollViewer_PointerCanceled(object sender, Microsoft.UI.Xaml.Input.PointerRoutedEventArgs e)
    {
        if (_isDraggingProviderScroll)
        {
            _isDraggingProviderScroll = false;
            ProviderScrollViewer.ReleasePointerCapture(e.Pointer);
        }
    }

    private void ProviderScrollViewer_PointerCaptureLost(object sender, Microsoft.UI.Xaml.Input.PointerRoutedEventArgs e)
    {
        _isDraggingProviderScroll = false;
    }

}
