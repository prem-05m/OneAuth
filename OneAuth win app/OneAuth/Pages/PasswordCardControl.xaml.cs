using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;
using OneAuth.Models;
using Windows.ApplicationModel.DataTransfer;
using Windows.UI;

namespace OneAuth.Pages;

public sealed partial class PasswordCardControl : UserControl
{
    public static readonly DependencyProperty EntryDataProperty =
        DependencyProperty.Register(nameof(EntryData), typeof(PasswordEntryUi), typeof(PasswordCardControl),
            new PropertyMetadata(null, OnEntryDataChanged));

    public PasswordEntryUi? EntryData
    {
        get => (PasswordEntryUi?)GetValue(EntryDataProperty);
        set => SetValue(EntryDataProperty, value);
    }

    public event EventHandler<PasswordEntryUi>? CardClick;
    public event EventHandler<PasswordEntryUi>? RightCardClick;
    public event EventHandler<PasswordEntryUi>? CopyPasswordClick;

    private bool _isRevealed = false;
    private DispatcherTimer? _hideTimer;

    public PasswordCardControl() => InitializeComponent();

    private static void OnEntryDataChanged(DependencyObject d, DependencyPropertyChangedEventArgs e)
    {
        if (d is PasswordCardControl ctrl && e.NewValue is PasswordEntryUi entry)
            ctrl.SetupCard(entry);
    }

    private void SetupCard(PasswordEntryUi entry)
    {
        TitleText.Text = entry.Title;
        UsernameText.Text = string.IsNullOrEmpty(entry.Username) ? entry.WebsiteUrl ?? "" : entry.Username;
        PasswordRevealed.Text = entry.Password;

        var provider = ProviderData.FindById(entry.ProviderId ?? "other");
        byte r2, g2, b2;

        if (provider != null && provider.Id != "other")
            (r2, g2, b2) = provider.BrandColor;
        else
            (r2, g2, b2) = ProviderData.AvatarColor(entry.Title);

        AvatarBorder.Background = new SolidColorBrush(Color.FromArgb(255, r2, g2, b2));
        AvatarInitials.Text = ProviderData.GetInitials(entry.Title);
        AvatarInitials.Foreground = new SolidColorBrush(Microsoft.UI.Colors.White);
        
        AvatarImage.Opacity = 0;
        AvatarInitials.Opacity = 1;

        // Try load provider logo vector
        if (provider != null && provider.Id != "other")
        {
            var imagePath = System.IO.Path.Combine(System.AppContext.BaseDirectory, "Assets", "Providers", $"{provider.Id}.svg");
            if (System.IO.File.Exists(imagePath))
            {
                var bmp = new Microsoft.UI.Xaml.Media.Imaging.SvgImageSource();
                bmp.RasterizePixelWidth = 48;
                bmp.RasterizePixelHeight = 48;
                bmp.Opened += (s, ev) =>
                {
                    AvatarImage.Opacity = 1;
                    AvatarInitials.Opacity = 0;
                };
                AvatarImage.Source = bmp;
                bmp.UriSource = new System.Uri(imagePath);
            }
        }

        // Reset reveal state
        _isRevealed = false;
        _hideTimer?.Stop();
        
        int passLen = entry.Password?.Length ?? 8;
        if (passLen > 12) passLen = 12; // cap visual dots length for aesthetics
        PasswordMasked.Text = new string('•', passLen);
        
        PasswordMasked.Visibility = Visibility.Visible;
        PasswordRevealed.Visibility = Visibility.Collapsed;
        CopyBtn.Visibility = Visibility.Collapsed;
    }

    private void PasswordMasked_Tapped(object sender, TappedRoutedEventArgs e)
    {
        if (!_isRevealed)
            ShowPasswordFor10Seconds();
    }

    private void PasswordRevealed_Tapped(object sender, TappedRoutedEventArgs e)
    {
        CopyBtn_Click(sender, new RoutedEventArgs());
    }

    private void ShowPasswordFor10Seconds()
    {
        _isRevealed = true;
        PasswordMasked.Visibility = Visibility.Collapsed;
        PasswordRevealed.Visibility = Visibility.Visible;
        CopyBtn.Visibility = Visibility.Visible;

        _hideTimer?.Stop();
        _hideTimer = new DispatcherTimer { Interval = TimeSpan.FromSeconds(10) };
        _hideTimer.Tick += (s, e) => HidePassword();
        _hideTimer.Start();
    }

    private void HidePassword()
    {
        _isRevealed = false;
        _hideTimer?.Stop();
        PasswordMasked.Visibility = Visibility.Visible;
        PasswordRevealed.Visibility = Visibility.Collapsed;
        CopyBtn.Visibility = Visibility.Collapsed;
    }

    private void CopyBtn_Click(object sender, RoutedEventArgs e)
    {
        if (EntryData == null) return;
        var pkg = new DataPackage();
        pkg.SetText(EntryData.Password);
        Clipboard.SetContent(pkg);
        CopyPasswordClick?.Invoke(this, EntryData);

        // Flash checkmark for 2s
        CopyIcon.Glyph = "\uE8FB";
        var timer = new DispatcherTimer { Interval = TimeSpan.FromSeconds(2) };
        timer.Tick += (s, ev) => { CopyIcon.Glyph = "\uE8C8"; timer.Stop(); };
        timer.Start();
    }

    private void CardBorder_RightTapped(object sender, RightTappedRoutedEventArgs e)
    {
        if (EntryData != null)
            RightCardClick?.Invoke(this, EntryData);
    }
}
