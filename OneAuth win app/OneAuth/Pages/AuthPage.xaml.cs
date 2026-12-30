using Microsoft.UI.Dispatching;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Navigation;
using OneAuth.Models;
using OneAuth.ViewModels;
using System;
using System.ComponentModel;
using System.Linq;

namespace OneAuth.Pages;

public sealed partial class AuthPage : Page
{
    private AuthViewModel? _vm;
    private TotpCardState? _editingState;

    public AuthPage()
    {
        this.InitializeComponent();
    }

    protected override async void OnNavigatedTo(NavigationEventArgs e)
    {
        base.OnNavigatedTo(e);
        _vm = new AuthViewModel(App.TotpRepository, DispatcherQueue.GetForCurrentThread());
        _vm.PropertyChanged += Vm_PropertyChanged;
        Services.LocalSyncServer.SyncCompleted += LocalSyncServer_SyncCompleted;
        await _vm.LoadAsync();
        UpdateUI();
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

    private void Vm_PropertyChanged(object? sender, PropertyChangedEventArgs e)
    {
        if (e.PropertyName is nameof(AuthViewModel.Cards) or nameof(AuthViewModel.IsLoading))
        {
            UpdateUI();
        }
    }

    private void UpdateUI()
    {
        if (_vm == null) return;
        
        LoadingRing.Visibility = Visibility.Collapsed;
        
        if (_vm.Cards.Count == 0)
        {
            EmptyState.Visibility = Visibility.Visible;
            MainScroll.Visibility = Visibility.Collapsed;
        }
        else
        {
            EmptyState.Visibility = Visibility.Collapsed;
            MainScroll.Visibility = Visibility.Visible;
            TotpList.ItemsSource = _vm.Cards;
        }
    }

    public void TriggerAdd()
    {
        MainScroll.Visibility = Visibility.Collapsed;
        EmptyState.Visibility = Visibility.Collapsed;
        AddTotpOverlay.Visibility = Visibility.Visible;
    }

    private void SyncFromMobile_Click(object sender, RoutedEventArgs e)
    {
        Frame.Navigate(typeof(SyncPage));
    }

    private void CancelAdd_Click(object sender, RoutedEventArgs e)
    {
        AddTotpOverlay.Visibility = Visibility.Collapsed;
        UpdateUI();
    }

    private void CancelEdit_Click(object sender, RoutedEventArgs e)
    {
        EditTotpOverlay.Visibility = Visibility.Collapsed;
        _editingState = null;
        UpdateUI();
    }

    private async void SaveEdit_Click(object sender, RoutedEventArgs e)
    {
        if (_editingState != null && _vm != null)
        {
            var provider = EditProviderBox.Text.Trim();
            var account = EditAccountBox.Text.Trim();
            await _vm.UpdateAccountAsync(_editingState.Account.Id, provider, account);
            EditTotpOverlay.Visibility = Visibility.Collapsed;
            _editingState = null;
            UpdateUI();
        }
    }

    private void TotpCard_CopyClick(object sender, TotpCardState state)
    {
        var dataPackage = new Windows.ApplicationModel.DataTransfer.DataPackage();
        dataPackage.SetText(state.Code);
        Windows.ApplicationModel.DataTransfer.Clipboard.SetContent(dataPackage);
        _ = ShowToastAsync("Code copied!");
    }

    private async System.Threading.Tasks.Task ShowToastAsync(string message)
    {
        if (App.CurrentWindow is MainWindow mw)
            await mw.ShowToastAsync(message);
    }

    private void TotpCard_RightCardClick(object sender, TotpCardState state)
    {
        var flyout = new MenuFlyout();

        var copyItem = new MenuFlyoutItem
        {
            Text = "Copy Code",
            Icon = new FontIcon { Glyph = "\uE8C8", FontFamily = new Microsoft.UI.Xaml.Media.FontFamily("Segoe MDL2 Assets") }
        };
        copyItem.Click += (_, _) =>
        {
            TotpCard_CopyClick(sender, state);
        };

        var editItem = new MenuFlyoutItem
        {
            Text = "Edit",
            Icon = new FontIcon { Glyph = "\uE70F", FontFamily = new Microsoft.UI.Xaml.Media.FontFamily("Segoe MDL2 Assets") }
        };
        editItem.Click += (_, _) => OpenEditOverlay(state);

        var deleteItem = new MenuFlyoutItem
        {
            Text = "Delete",
            Icon = new FontIcon { Glyph = "\uE74D", FontFamily = new Microsoft.UI.Xaml.Media.FontFamily("Segoe MDL2 Assets") },
            Foreground = new Microsoft.UI.Xaml.Media.SolidColorBrush(Windows.UI.Color.FromArgb(255, 217, 48, 37))
        };
        deleteItem.Click += (_, _) => _ = ConfirmDeleteAsync(state);

        flyout.Items.Add(copyItem);
        flyout.Items.Add(new MenuFlyoutSeparator());
        flyout.Items.Add(editItem);
        flyout.Items.Add(deleteItem);

        if (sender is FrameworkElement fe)
            flyout.ShowAt(fe);
    }

    private void OpenEditOverlay(TotpCardState state)
    {
        _editingState = state;
        EditProviderBox.Text = state.Account.ProviderName;
        EditAccountBox.Text = state.Account.AccountName;
        MainScroll.Visibility = Visibility.Collapsed;
        EmptyState.Visibility = Visibility.Collapsed;
        EditTotpOverlay.Visibility = Visibility.Visible;
    }

    private async System.Threading.Tasks.Task ConfirmDeleteAsync(TotpCardState state)
    {
        await System.Threading.Tasks.Task.Delay(200); // let flyout close
        var confirm = new ContentDialog
        {
            Title = "Delete Account",
            Content = $"Delete \"{state.Account.AccountName}\"? This cannot be undone.",
            PrimaryButtonText = "Delete",
            CloseButtonText = "Cancel",
            XamlRoot = XamlRoot,
            DefaultButton = ContentDialogButton.Close
        };
        if (await confirm.ShowAsync() == ContentDialogResult.Primary)
        {
            if (_vm != null)
            {
                await _vm.DeleteAccountAsync(state.Account.Id);
                UpdateUI();
            }
        }
    }
}
