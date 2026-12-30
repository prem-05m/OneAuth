using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Shapes;
using OneAuth.Models;
using OneAuth.ViewModels;
using Windows.UI;

namespace OneAuth.Dialogs;

public sealed class TotpDetailDialog : ContentDialog
{
    private readonly TotpCardState _state;
    private readonly TextBlock _codeText;
    private readonly TextBlock _secondsText;
    private readonly Microsoft.UI.Xaml.Shapes.Path _arcPath;
    private DispatcherTimer? _timer;

    // Brand colours matching AppTheme.xaml exactly
    private static readonly Color BrandGreen     = Color.FromArgb(255, 110, 231, 183); // #6EE7B7
    private static readonly Color BrandGreenDark = Color.FromArgb(255,  16, 185, 129); // #10B981
    private static readonly Color CardSurface    = Color.FromArgb(255,  16,  16,  16); // #101010
    private static readonly Color TextPrimary    = Color.FromArgb(255, 237, 237, 242); // #EDEDF2
    private static readonly Color TextSecondary  = Color.FromArgb(153, 176, 176, 192); // 60% #B0B0C0
    private static readonly Color DangerColor    = Color.FromArgb(255, 217,  48,  37); // #D93025

    public event EventHandler<string>? DeleteRequested;

    public TotpDetailDialog(TotpCardState state)
    {
        _state = state;
        Title  = "";

        // Strip all native ContentDialog chrome
        this.Resources["ContentDialogBackground"]  = new SolidColorBrush(Microsoft.UI.Colors.Transparent);
        this.Resources["ContentDialogBorderBrush"] = new SolidColorBrush(Microsoft.UI.Colors.Transparent);
        this.Resources["ContentDialogTopOverlay"]  = new SolidColorBrush(Microsoft.UI.Colors.Transparent);
        this.Resources["ContentDialogBorderWidth"] = new Thickness(0);
        this.Resources["ContentDialogPadding"]     = new Thickness(0);
        this.Resources["ContentDialogTitleMargin"] = new Thickness(0);

        RequestedTheme = ElementTheme.Dark;

        var (r, g, b) = ProviderData.AvatarColor(state.Account.ProviderName);

        // ── Avatar with soft glow halo ──────────────────────────────────
        var avatarGlow = new Border
        {
            Width = 88, Height = 88,
            CornerRadius = new CornerRadius(44),
            Background   = new SolidColorBrush(Color.FromArgb(35, r, g, b)),
            HorizontalAlignment = HorizontalAlignment.Center,
            Margin  = new Thickness(0, 4, 0, 20),
            Padding = new Thickness(8)
        };
        var avatar = new Border
        {
            Width = 72, Height = 72,
            CornerRadius = new CornerRadius(36),
            Background   = new SolidColorBrush(Color.FromArgb(255, r, g, b)),
            HorizontalAlignment = HorizontalAlignment.Center
        };
        var initials = new TextBlock
        {
            Text = ProviderData.GetInitials(state.Account.ProviderName),
            FontSize   = 26,
            FontWeight = Microsoft.UI.Text.FontWeights.Bold,
            Foreground = new SolidColorBrush(Microsoft.UI.Colors.White),
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment   = VerticalAlignment.Center
        };
        avatar.Child     = initials;
        avatarGlow.Child = avatar;

        // ── Provider / Account labels ────────────────────────────────────
        var providerName = new TextBlock
        {
            Text = state.Account.ProviderName,
            FontSize   = 20,
            FontWeight = Microsoft.UI.Text.FontWeights.SemiBold,
            Foreground = new SolidColorBrush(TextPrimary),
            HorizontalAlignment = HorizontalAlignment.Center
        };
        var accountName = new TextBlock
        {
            Text = state.Account.AccountName,
            FontSize   = 13,
            Foreground = new SolidColorBrush(TextSecondary),
            HorizontalAlignment = HorizontalAlignment.Center,
            Margin = new Thickness(0, 3, 0, 28)
        };

        // ── OTP Code display ─────────────────────────────────────────────
        _codeText = new TextBlock
        {
            FontSize         = 44,
            FontWeight       = Microsoft.UI.Text.FontWeights.Bold,
            FontFamily       = new FontFamily("Consolas"),
            Foreground       = new SolidColorBrush(BrandGreen),
            HorizontalAlignment = HorizontalAlignment.Center,
            CharacterSpacing = 50
        };

        // Arc countdown ring
        var arcCanvas = new Canvas { Width = 22, Height = 22 };
        var bgRing = new Ellipse
        {
            Width = 22, Height = 22,
            Stroke          = new SolidColorBrush(Color.FromArgb(35, 255, 255, 255)),
            StrokeThickness = 2,
            Fill            = new SolidColorBrush(Microsoft.UI.Colors.Transparent)
        };
        _arcPath = new Microsoft.UI.Xaml.Shapes.Path
        {
            Stroke          = new SolidColorBrush(BrandGreen),
            StrokeThickness = 2,
            Fill            = new SolidColorBrush(Microsoft.UI.Colors.Transparent)
        };
        arcCanvas.Children.Add(bgRing);
        arcCanvas.Children.Add(_arcPath);

        _secondsText = new TextBlock
        {
            FontSize  = 13,
            Foreground = new SolidColorBrush(TextSecondary),
            VerticalAlignment = VerticalAlignment.Center
        };
        var dot = new TextBlock
        {
            Text = "·", FontSize = 13,
            Foreground        = new SolidColorBrush(Color.FromArgb(60, 255, 255, 255)),
            VerticalAlignment = VerticalAlignment.Center
        };
        var tapHint = new TextBlock
        {
            Text = "Tap to copy", FontSize = 12,
            Foreground        = new SolidColorBrush(Color.FromArgb(100, 110, 231, 183)),
            VerticalAlignment = VerticalAlignment.Center
        };

        var timerRow = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            HorizontalAlignment = HorizontalAlignment.Center,
            Spacing = 8,
            Margin  = new Thickness(0, 12, 0, 0),
            Children = { arcCanvas, _secondsText, dot, tapHint }
        };

        // Code card — dark green-tinted panel matching the brand
        var codeCard = new Border
        {
            Background      = new SolidColorBrush(Color.FromArgb(255, 14, 20, 17)),
            BorderBrush     = new SolidColorBrush(Color.FromArgb(45, 110, 231, 183)),
            BorderThickness = new Thickness(1),
            CornerRadius    = new CornerRadius(20),
            Padding = new Thickness(24, 20, 24, 20),
            Margin  = new Thickness(0, 0, 0, 28)
        };
        codeCard.Tapped += (_, _) => CopyCode();

        var codeStack = new StackPanel { Children = { _codeText, timerRow } };
        codeCard.Child = codeStack;

        // ── Buttons ───────────────────────────────────────────────────────
        // Delete — danger style matching SettingsPage #1AD93025 / #33D93025
        var deleteBtn = new Button
        {
            Content = "Delete Account",
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Height = 52, CornerRadius = new CornerRadius(100),
            Background      = new SolidColorBrush(Color.FromArgb(26, 217, 48, 37)),
            BorderBrush     = new SolidColorBrush(Color.FromArgb(51, 217, 48, 37)),
            BorderThickness = new Thickness(1),
            Foreground      = new SolidColorBrush(DangerColor),
            FontSize = 15, FontWeight = Microsoft.UI.Text.FontWeights.SemiBold
        };
        deleteBtn.Click += (_, _) => DeleteRequested?.Invoke(this, _state.Account.Id);

        // Close — tonal style: CardSurface bg, BrandGreen fg (matches TonalButtonStyle)
        var customCloseBtn = new Button
        {
            Content = "Close",
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Height = 52, CornerRadius = new CornerRadius(100),
            Background      = new SolidColorBrush(CardSurface),
            BorderBrush     = new SolidColorBrush(Color.FromArgb(26, 255, 255, 255)),
            BorderThickness = new Thickness(1),
            Foreground      = new SolidColorBrush(BrandGreen),
            FontSize = 15, FontWeight = Microsoft.UI.Text.FontWeights.SemiBold,
            Margin = new Thickness(0, 8, 0, 0)
        };
        customCloseBtn.Click += (_, _) => Hide();

        // ── Main content stack ──────────────────────────────────────────
        var mainStack = new StackPanel
        {
            MinWidth = 340, Spacing = 0,
            Children = { avatarGlow, providerName, accountName, codeCard, deleteBtn, customCloseBtn }
        };

        // ── Green gradient top-accent bar ───────────────────────────────
        var accentBar = new Border
        {
            Height = 3, CornerRadius = new CornerRadius(24, 24, 0, 0),
            Background = new LinearGradientBrush
            {
                StartPoint = new Windows.Foundation.Point(0, 0),
                EndPoint   = new Windows.Foundation.Point(1, 0),
                GradientStops =
                {
                    new GradientStop { Color = BrandGreenDark, Offset = 0   },
                    new GradientStop { Color = BrandGreen,     Offset = 0.5 },
                    new GradientStop { Color = BrandGreenDark, Offset = 1   }
                }
            }
        };

        // ── Card body (CardSurface bg, CardBorderBrush border) ──────────
        var cardBody = new Border
        {
            Background      = new SolidColorBrush(CardSurface),
            BorderBrush     = new SolidColorBrush(Color.FromArgb(26, 255, 255, 255)),
            BorderThickness = new Thickness(1, 0, 1, 1),
            CornerRadius    = new CornerRadius(0, 0, 24, 24),
            Padding         = new Thickness(32, 28, 32, 28),
            Child           = mainStack
        };

        // ── Outer wrapper: accent bar stacked above card body ───────────
        var wrapper = new StackPanel { Spacing = 0 };
        wrapper.Children.Add(accentBar);
        wrapper.Children.Add(cardBody);

        // Full rounded outer outline
        var outerBorder = new Border
        {
            CornerRadius    = new CornerRadius(24),
            BorderBrush     = new SolidColorBrush(Color.FromArgb(26, 255, 255, 255)),
            BorderThickness = new Thickness(1),
            Child           = wrapper
        };

        Content = outerBorder;

        Opened += (_, _) => StartTimer();
        Closed  += (_, _) => _timer?.Stop();

        Refresh();
    }

    private void CopyCode()
    {
        var pkg = new Windows.ApplicationModel.DataTransfer.DataPackage();
        pkg.SetText(_state.Code);
        Windows.ApplicationModel.DataTransfer.Clipboard.SetContent(pkg);
    }

    private void StartTimer()
    {
        _timer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(500) };
        _timer.Tick += (_, _) => Refresh();
        _timer.Start();
    }

    private void Refresh()
    {
        _codeText.Text = _state.Code.Length == 6
            ? $"{_state.Code[..3]} {_state.Code[3..]}"
            : _state.Code;
        _secondsText.Text = $"{_state.SecondsRemaining}s";
        DrawArc(_state.SecondsRemaining, (int)_state.Account.Period);
    }

    private void DrawArc(int sec, int period)
    {
        const double cx = 11, cy = 11, r = 9;
        double progress = (double)sec / period;
        double angle    = progress * 360.0;
        if (angle >= 360) angle = 359.99;

        double startRad = -Math.PI / 2;
        double endRad   = startRad + angle * Math.PI / 180;

        double x1 = cx + r * Math.Cos(startRad), y1 = cy + r * Math.Sin(startRad);
        double x2 = cx + r * Math.Cos(endRad),   y2 = cy + r * Math.Sin(endRad);

        int largeArc = angle > 180 ? 1 : 0;
        _arcPath.Data = (Microsoft.UI.Xaml.Media.Geometry)Microsoft.UI.Xaml.Markup.XamlReader.Load(
            $"<Geometry xmlns='http://schemas.microsoft.com/winfx/2006/xaml/presentation'>" +
            $"M {x1:F2},{y1:F2} A {r},{r} 0 {largeArc} 1 {x2:F2},{y2:F2}" +
            $"</Geometry>");
    }
}
