using Microsoft.UI;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Shapes;
using OneAuth.Models;
using OneAuth.ViewModels;
using Windows.UI;

namespace OneAuth.Pages;

public sealed partial class TotpCardControl : UserControl
{
    public static readonly DependencyProperty AccountDataProperty =
        DependencyProperty.Register(nameof(AccountData), typeof(TotpCardState), typeof(TotpCardControl),
            new PropertyMetadata(null, OnAccountDataChanged));

    public TotpCardState? AccountData
    {
        get => (TotpCardState?)GetValue(AccountDataProperty);
        set => SetValue(AccountDataProperty, value);
    }

    public event EventHandler<TotpCardState>? CopyClick;
    public event EventHandler<TotpCardState>? RightCardClick;

    private DispatcherTimer? _hideTimer;
    private bool _isCodeVisible = false;

    public TotpCardControl()
    {
        InitializeComponent();
        _hideTimer = new DispatcherTimer { Interval = TimeSpan.FromSeconds(10) };
        _hideTimer.Tick += (s, e) =>
        {
            _hideTimer.Stop();
            _isCodeVisible = false;
            RefreshCode();
        };
    }

    private static void OnAccountDataChanged(DependencyObject d, DependencyPropertyChangedEventArgs e)
    {
        if (d is TotpCardControl ctrl && e.NewValue is TotpCardState state)
        {
            ctrl.SetupCard(state);
            state.PropertyChanged += ctrl.State_PropertyChanged;
        }
    }

    private void State_PropertyChanged(object? sender, System.ComponentModel.PropertyChangedEventArgs e)
    {
        DispatcherQueue.TryEnqueue(() => RefreshCode());
    }

    private void SetupCard(TotpCardState state)
    {
        ProviderNameText.Text = state.Account.ProviderName;
        AccountNameText.Text = state.Account.AccountName;

        var provider = ProviderData.All.FirstOrDefault(p => string.Equals(p.DisplayName, state.Account.ProviderName, System.StringComparison.OrdinalIgnoreCase));
        
        var (r, g, b) = provider != null ? provider.BrandColor : ProviderData.AvatarColor(state.Account.ProviderName);
        AvatarBorder.Background = new SolidColorBrush(Color.FromArgb(255, r, g, b));
        
        AvatarInitials.Text = ProviderData.GetInitials(state.Account.ProviderName);
        AvatarInitials.Foreground = new SolidColorBrush(Microsoft.UI.Colors.White);

        AvatarPath.Opacity = 0;
        AvatarInitials.Opacity = 1;

        // Try load provider logo vector
        if (provider != null && provider.Id != "other")
        {
            if (ProviderLogos.Paths.TryGetValue(provider.Id, out var pathData))
            {
                AvatarPath.Data = (Geometry)Microsoft.UI.Xaml.Markup.XamlReader.Load(
                    $"<Geometry xmlns='http://schemas.microsoft.com/winfx/2006/xaml/presentation'>{pathData}</Geometry>");
                AvatarPath.Opacity = 1;
                AvatarInitials.Opacity = 0;
            }
        }

        RefreshCode();
    }

    private void RefreshCode()
    {
        if (AccountData == null) return;
        CodeText.Text = _isCodeVisible
            ? FormatCode(AccountData.Code)
            : "••• •••";
        CopyBtn.Visibility = _isCodeVisible ? Visibility.Visible : Visibility.Collapsed;
        DrawTimerArc(AccountData.SecondsRemaining, (int)AccountData.Account.Period);
    }

    private static string FormatCode(string code) =>
        code.Length == 6 ? $"{code[..3]} {code[3..]}" :
        code.Length == 8 ? $"{code[..4]} {code[4..]}" : code;

    private void DrawTimerArc(int secondsRemaining, int period)
    {
        const double cx = 18, cy = 18, r = 15;
        double progress = (double)secondsRemaining / period;
        double angle = progress * 360.0;

        // Clamp
        if (angle >= 360) angle = 359.99;
        if (angle <= 0) angle = 0;

        double startRad = -Math.PI / 2;
        double endRad = startRad + (angle * Math.PI / 180);

        double x1 = cx + r * Math.Cos(startRad);
        double y1 = cy + r * Math.Sin(startRad);
        double x2 = cx + r * Math.Cos(endRad);
        double y2 = cy + r * Math.Sin(endRad);

        int largeArc = angle > 180 ? 1 : 0;
        TimerArcPath.Data = (Geometry)Microsoft.UI.Xaml.Markup.XamlReader.Load(
            $"<Geometry xmlns='http://schemas.microsoft.com/winfx/2006/xaml/presentation'>" +
            $"M {x1:F2},{y1:F2} A {r},{r} 0 {largeArc} 1 {x2:F2},{y2:F2}" +
            $"</Geometry>");
    }


    private void CardBorder_Tapped(object sender, TappedRoutedEventArgs e)
    {
        if (!_isCodeVisible)
        {
            _isCodeVisible = true;
            RefreshCode();
            _hideTimer?.Start();
        }
        else
        {
            // Second tap = copy
            if (AccountData != null)
                CopyClick?.Invoke(this, AccountData);
        }
    }

    private void CardBorder_RightTapped(object sender, RightTappedRoutedEventArgs e)
    {
        if (AccountData != null)
            RightCardClick?.Invoke(this, AccountData);
    }

    private void CopyBtn_Click(object sender, RoutedEventArgs e)
    {
        if (AccountData != null)
            CopyClick?.Invoke(this, AccountData);
    }
}
