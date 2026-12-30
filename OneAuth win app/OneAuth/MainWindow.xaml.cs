using System;
using System.Threading.Tasks;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media.Animation;
using OneAuth.Pages;

namespace OneAuth;

public sealed partial class MainWindow : Window
{
    public MainWindow()
    {
        try { InitializeComponent(); } catch(System.Exception ex) { System.IO.File.WriteAllText("D:\\OneAuth\\crash_main.log", ex.ToString()); }
        ExtendsContentIntoTitleBar = true;
        
        _inactivityTimer = new DispatcherTimer { Interval = TimeSpan.FromSeconds(1) };
        _inactivityTimer.Tick += InactivityTimer_Tick;
        _inactivityTimer.Start();
        _lastActivity = DateTime.Now;

        var hwnd = WinRT.Interop.WindowNative.GetWindowHandle(this);
        var windowId = Microsoft.UI.Win32Interop.GetWindowIdFromWindow(hwnd);
        var appWindow = Microsoft.UI.Windowing.AppWindow.GetFromWindowId(windowId);
        appWindow.SetIcon("OneAuth.ico");
        
        OneAuth.Security.WindowsHelloHelper.MainWindowHandle = hwnd;

        var rootElement = this.Content as FrameworkElement;
        if (rootElement != null)
        {
            rootElement.ActualThemeChanged += (s, e) => UpdateTitleBar(appWindow, rootElement.ActualTheme);
            UpdateTitleBar(appWindow, rootElement.ActualTheme);
            
            // Inactivity tracking
            rootElement.PointerMoved += (s, e) => _lastActivity = DateTime.Now;
            rootElement.PointerPressed += (s, e) => _lastActivity = DateTime.Now;
            rootElement.KeyDown += (s, e) => _lastActivity = DateTime.Now;
        }

        // Start with lock screen
        LockFrame.Navigate(typeof(LockPage), this);
    }

    private void UpdateTitleBar(Microsoft.UI.Windowing.AppWindow appWindow, ElementTheme theme)
    {
        if (Microsoft.UI.Windowing.AppWindowTitleBar.IsCustomizationSupported() && appWindow.TitleBar != null)
        {
            bool isDark = theme == ElementTheme.Dark || (theme == ElementTheme.Default && Application.Current.RequestedTheme == ApplicationTheme.Dark);
            appWindow.TitleBar.ButtonForegroundColor = isDark ? Microsoft.UI.Colors.White : Microsoft.UI.Colors.Black;
            appWindow.TitleBar.ButtonHoverBackgroundColor = isDark ? Microsoft.UI.ColorHelper.FromArgb(25, 255, 255, 255) : Microsoft.UI.ColorHelper.FromArgb(25, 0, 0, 0);
            appWindow.TitleBar.ButtonHoverForegroundColor = isDark ? Microsoft.UI.Colors.White : Microsoft.UI.Colors.Black;
            appWindow.TitleBar.ButtonPressedBackgroundColor = isDark ? Microsoft.UI.ColorHelper.FromArgb(51, 255, 255, 255) : Microsoft.UI.ColorHelper.FromArgb(51, 0, 0, 0);
            appWindow.TitleBar.ButtonPressedForegroundColor = isDark ? Microsoft.UI.Colors.White : Microsoft.UI.Colors.Black;
        }
    }
    
    private DispatcherTimer _inactivityTimer;
    private DateTime _lastActivity;

    private void InactivityTimer_Tick(object? sender, object e)
    {
        bool isSyncPage = ContentFrame.Content is SyncPage;

        if (isSyncPage)
        {
            if ((DateTime.Now - _lastActivity).TotalSeconds >= 120)
            {
                if (MainShell.Visibility == Visibility.Visible)
                {
                    MainShell.Visibility = Visibility.Collapsed;
                    LockFrame.Visibility = Visibility.Visible;
                    LockFrame.Navigate(typeof(LockPage), this);
                }
            }
        }
        else if (App.Settings.InactivityLockEnabled && App.Settings.InactivitySeconds > 0)
        {
            if ((DateTime.Now - _lastActivity).TotalSeconds >= App.Settings.InactivitySeconds)
            {
                if (MainShell.Visibility == Visibility.Visible)
                {
                    MainShell.Visibility = Visibility.Collapsed;
                    LockFrame.Visibility = Visibility.Visible;
                    LockFrame.Navigate(typeof(LockPage), this);
                }
            }
        }
    }

    public void OnUnlocked()
    {
        _lastActivity = DateTime.Now;
        MainShell.Visibility = Visibility.Visible;
        LockFrame.Visibility = Visibility.Collapsed;

        // Navigate to Auth page by default only if no page is currently loaded
        if (ContentFrame.Content == null)
        {
            NavView.SelectedItem = NavAuth;
            ContentFrame.Navigate(typeof(AuthPage), null, new SlideNavigationTransitionInfo());
        }
    }

    private NavigationViewItem? _lastSelectedItem;

    private async void NavView_SelectionChanged(NavigationView sender, NavigationViewSelectionChangedEventArgs args)
    {
        if (args.SelectedItem is NavigationViewItem item)
        {
            var tag = item.Tag?.ToString();
            
            if (tag == "sync")
            {
                bool verified = await Security.WindowsHelloHelper.RequestVerificationAsync("Unlock to pair with your mobile device.");
                if (!verified)
                {
                    sender.SelectedItem = _lastSelectedItem;
                    return;
                }
            }
            
            _lastSelectedItem = item;
            
            Type? pageType = tag switch
            {
                "auth"      => typeof(AuthPage),
                "passwords" => typeof(PasswordsPage),
                "settings"  => typeof(SettingsPage),
                "sync"      => typeof(SyncPage),
                _           => null
            };
            if (pageType != null && ContentFrame.CurrentSourcePageType != pageType)
            {
                ContentFrame.Navigate(pageType, null, new SlideNavigationTransitionInfo { Effect = SlideNavigationTransitionEffect.FromRight });
            }
        }
    }

    private void AddButton_Click(object sender, RoutedEventArgs e)
    {
        // Trigger add based on current page
        if (ContentFrame.Content is AuthPage authPage)
            authPage.TriggerAdd();
        else if (ContentFrame.Content is PasswordsPage passwordsPage)
            passwordsPage.TriggerAdd();
    }

    public async Task ShowToastAsync(string message)
    {
        ToastText.Text = message;
        ToastBorder.Visibility = Visibility.Visible;

        var fadeIn = new DoubleAnimation { From = 0, To = 1, Duration = new Duration(TimeSpan.FromMilliseconds(200)) };
        var sb = new Storyboard();
        Storyboard.SetTarget(fadeIn, ToastBorder);
        Storyboard.SetTargetProperty(fadeIn, "Opacity");
        sb.Children.Add(fadeIn);
        sb.Begin();

        await Task.Delay(2500);

        var fadeOut = new DoubleAnimation { From = 1, To = 0, Duration = new Duration(TimeSpan.FromMilliseconds(300)) };
        var sb2 = new Storyboard();
        Storyboard.SetTarget(fadeOut, ToastBorder);
        Storyboard.SetTargetProperty(fadeOut, "Opacity");
        sb2.Children.Add(fadeOut);
        sb2.Completed += (_, _) => ToastBorder.Visibility = Visibility.Collapsed;
        sb2.Begin();
    }

    private void NavView_PaneOpening(Microsoft.UI.Xaml.Controls.NavigationView sender, object args) 
    { 
        CustomLogoText.Visibility = Visibility.Visible; 
        AddButtonText.Visibility = Visibility.Visible; 
        AddButtonContainer.Margin = new Thickness(12, 0, 12, 12);
        AddButton.Width = double.NaN;
        AddButton.ClearValue(Button.PaddingProperty);
        AddButton.HorizontalAlignment = HorizontalAlignment.Stretch;
        AddButton.CornerRadius = new CornerRadius(22);
        
        var panel = AddButton.Content as StackPanel;
        if (panel != null) {
            panel.HorizontalAlignment = HorizontalAlignment.Left;
            panel.Margin = new Thickness(12, 0, 0, 0);
            panel.Spacing = 8;
        }
    }
    
    private void NavView_PaneClosing(Microsoft.UI.Xaml.Controls.NavigationView sender, Microsoft.UI.Xaml.Controls.NavigationViewPaneClosingEventArgs args) 
    { 
        CustomLogoText.Visibility = Visibility.Collapsed; 
        AddButtonText.Visibility = Visibility.Collapsed; 
        AddButtonContainer.Margin = new Thickness(18, 0, 18, 12);
        AddButton.Width = 44;
        AddButton.Padding = new Thickness(0);
        AddButton.HorizontalAlignment = HorizontalAlignment.Center;
        AddButton.CornerRadius = new CornerRadius(22);

        var panel = AddButton.Content as StackPanel;
        if (panel != null) {
            panel.HorizontalAlignment = HorizontalAlignment.Center;
            panel.Margin = new Thickness(0);
            panel.Spacing = 0;
        }
    }
    
    private void NavView_DisplayModeChanged(Microsoft.UI.Xaml.Controls.NavigationView sender, Microsoft.UI.Xaml.Controls.NavigationViewDisplayModeChangedEventArgs args)
    {
        if (!sender.IsPaneOpen)
        {
            CustomLogoText.Visibility = Visibility.Collapsed; 
            AddButtonText.Visibility = Visibility.Collapsed; 
            AddButtonContainer.Margin = new Thickness(18, 0, 18, 12);
            AddButton.Width = 44;
            AddButton.Padding = new Thickness(0);
            AddButton.HorizontalAlignment = HorizontalAlignment.Center;
            AddButton.CornerRadius = new CornerRadius(22);

            var panel = AddButton.Content as StackPanel;
            if (panel != null) {
                panel.HorizontalAlignment = HorizontalAlignment.Center;
                panel.Margin = new Thickness(0);
                panel.Spacing = 0;
            }
        }
        else
        {
            CustomLogoText.Visibility = Visibility.Visible; 
            AddButtonText.Visibility = Visibility.Visible; 
            AddButtonContainer.Margin = new Thickness(12, 0, 12, 12);
            AddButton.Width = double.NaN;
            AddButton.ClearValue(Button.PaddingProperty);
            AddButton.HorizontalAlignment = HorizontalAlignment.Stretch;
            AddButton.CornerRadius = new CornerRadius(22);

            var panel = AddButton.Content as StackPanel;
            if (panel != null) {
                panel.HorizontalAlignment = HorizontalAlignment.Left;
                panel.Margin = new Thickness(12, 0, 0, 0);
                panel.Spacing = 8;
            }
        }
    }

    private void CustomToggleButton_Click(object sender, RoutedEventArgs e)
    {
        NavView.IsPaneOpen = !NavView.IsPaneOpen;
    }
}


