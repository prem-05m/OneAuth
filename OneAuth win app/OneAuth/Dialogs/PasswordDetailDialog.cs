using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using OneAuth.Models;
using Windows.UI;

namespace OneAuth.Dialogs;

public sealed class PasswordDetailDialog : ContentDialog
{
    private readonly PasswordEntryUi _entry;
    private bool _passVisible = false;
    private readonly TextBlock _passText;
    private readonly Button _toggleBtn;

    public event EventHandler<string>? DeleteRequested;
    public event EventHandler<EventArgs>? CopyPasswordRequested;
    public event EventHandler<EventArgs>? CopyUsernameRequested;

    public PasswordDetailDialog(PasswordEntryUi entry)
    {
        _entry = entry;
        Title = "";
        
        // Remove native WinUI 3 ContentDialog styles completely
        this.Resources["ContentDialogBackground"] = new SolidColorBrush(Microsoft.UI.Colors.Transparent);
        this.Resources["ContentDialogBorderBrush"] = new SolidColorBrush(Microsoft.UI.Colors.Transparent);
        this.Resources["ContentDialogTopOverlay"] = new SolidColorBrush(Microsoft.UI.Colors.Transparent);
        this.Resources["ContentDialogBorderWidth"] = new Thickness(0);
        this.Resources["ContentDialogPadding"] = new Thickness(0);
        this.Resources["ContentDialogTitleMargin"] = new Thickness(0);
        
        RequestedTheme = ElementTheme.Dark;

        var (r, g, b) = ProviderData.AvatarColor(entry.Title);

        // Avatar
        var avatar = new Border
        {
            Width = 72, Height = 72,
            CornerRadius = new CornerRadius(36),
            Background = new SolidColorBrush(Color.FromArgb(255, r, g, b)),
            HorizontalAlignment = HorizontalAlignment.Center,
            Margin = new Thickness(0, 0, 0, 12)
        };
        avatar.Child = new TextBlock
        {
            Text = ProviderData.GetInitials(entry.Title),
            FontSize = 26,
            FontWeight = Microsoft.UI.Text.FontWeights.Bold,
            Foreground = new SolidColorBrush(Microsoft.UI.Colors.White),
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };

        var titleText = new TextBlock
        {
            Text = entry.Title,
            FontSize = 20,
            FontWeight = Microsoft.UI.Text.FontWeights.SemiBold,
            Foreground = (Brush)Application.Current.Resources["TextPrimaryBrush"],
            HorizontalAlignment = HorizontalAlignment.Center
        };
        var urlText = new TextBlock
        {
            Text = entry.WebsiteUrl?.Replace("https://", "") ?? "",
            FontSize = 12,
            Foreground = (Brush)Application.Current.Resources["TextSecondaryBrush"],
            HorizontalAlignment = HorizontalAlignment.Center,
            Margin = new Thickness(0, 2, 0, 20),
            Visibility = string.IsNullOrEmpty(entry.WebsiteUrl) ? Visibility.Collapsed : Visibility.Visible
        };

        // Details card
        var detailsCard = new Border
        {
            Background = (Brush)Application.Current.Resources["CardSurfaceBrush"],
            BorderBrush = (Brush)Application.Current.Resources["CardBorderBrush"],
            BorderThickness = new Thickness(1),
            CornerRadius = new CornerRadius(20),
            Padding = new Thickness(24, 20, 24, 20),
            Margin = new Thickness(0, 0, 0, 20)
        };

        var detailsContent = new StackPanel { Spacing = 16 };

        // Username row
        if (!string.IsNullOrEmpty(entry.Username))
        {
            detailsContent.Children.Add(BuildFieldRow("Username / Email", entry.Username, () => CopyUsernameRequested?.Invoke(this, EventArgs.Empty)));
            detailsContent.Children.Add(new Border { Height = 1, Background = (Brush)Application.Current.Resources["CardBorderBrush"] });
        }

        // Password row
        _passText = new TextBlock
        {
            Text = new string('•', Math.Min(entry.Password.Length, 20)),
            FontFamily = new FontFamily("Consolas"),
            FontSize = 16,
            Foreground = (Brush)Application.Current.Resources["TextPrimaryBrush"],
            VerticalAlignment = VerticalAlignment.Center,
            HorizontalAlignment = HorizontalAlignment.Left
        };

        _toggleBtn = new Button
        {
            Content = new FontIcon { Glyph = "\uE7B3", FontFamily = new FontFamily("Segoe MDL2 Assets"), FontSize = 16 },
            Background = new SolidColorBrush(Microsoft.UI.Colors.Transparent),
            Foreground = (Brush)Application.Current.Resources["TextSecondaryBrush"],
            Width = 36, Height = 36,
            Padding = new Thickness(0)
        };
        _toggleBtn.Click += (_, _) =>
        {
            _passVisible = !_passVisible;
            _passText.Text = _passVisible ? entry.Password : new string('•', Math.Min(entry.Password.Length, 20));
        };

        var copyPassBtn = new Button
        {
            Content = new FontIcon { Glyph = "\uE8C8", FontFamily = new FontFamily("Segoe MDL2 Assets"), FontSize = 16, Foreground = (Brush)Application.Current.Resources["BrandPrimaryBrush"] },
            Background = new SolidColorBrush(Microsoft.UI.Colors.Transparent),
            Width = 36, Height = 36,
            Padding = new Thickness(0)
        };
        copyPassBtn.Click += (_, _) => CopyPasswordRequested?.Invoke(this, EventArgs.Empty);

        var passRow = new Grid { Margin = new Thickness(0) };
        passRow.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(1, GridUnitType.Star) });
        passRow.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
        passRow.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });

        Grid.SetColumn(_passText, 0);
        Grid.SetColumn(_toggleBtn, 1);
        Grid.SetColumn(copyPassBtn, 2);
        passRow.Children.Add(_passText);
        passRow.Children.Add(_toggleBtn);
        passRow.Children.Add(copyPassBtn);

        var passFieldStack = new StackPanel { Spacing = 4 };
        passFieldStack.Children.Add(new TextBlock { Text = "Password", FontSize = 11, Foreground = (Brush)Application.Current.Resources["TextSecondaryBrush"] });
        passFieldStack.Children.Add(passRow);
        detailsContent.Children.Add(passFieldStack);

        // Notes
        if (!string.IsNullOrWhiteSpace(entry.Notes))
        {
            detailsContent.Children.Add(new Border { Height = 1, Background = (Brush)Application.Current.Resources["CardBorderBrush"] });
            var notesStack = new StackPanel { Spacing = 4 };
            notesStack.Children.Add(new TextBlock { Text = "Notes", FontSize = 11, Foreground = (Brush)Application.Current.Resources["TextSecondaryBrush"] });
            notesStack.Children.Add(new TextBlock { Text = entry.Notes, FontSize = 14, Foreground = (Brush)Application.Current.Resources["TextPrimaryBrush"], TextWrapping = TextWrapping.Wrap });
            detailsContent.Children.Add(notesStack);
        }

        detailsCard.Child = detailsContent;

        // Delete button
        var deleteBtn = new Button
        {
            Content = "Delete Entry",
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Height = 52,
            CornerRadius = new CornerRadius(100),
            Background = new SolidColorBrush(Color.FromArgb(80, 207, 102, 121)),
            Foreground = new SolidColorBrush(Color.FromArgb(255, 207, 102, 121)),
            FontSize = 15,
            FontWeight = Microsoft.UI.Text.FontWeights.SemiBold
        };
        deleteBtn.Click += async (_, _) =>
        {
            var confirm = new ContentDialog
            {
                Title = "Delete Entry",
                Content = $"Are you sure you want to delete \"{entry.Title}\"? This cannot be undone.",
                PrimaryButtonText = "Delete",
                CloseButtonText = "Cancel",
                XamlRoot = XamlRoot
            };
            if (await confirm.ShowAsync() == ContentDialogResult.Primary)
                DeleteRequested?.Invoke(this, entry.Id);
        };

        var customCloseBtn = new Button
        {
            Content = "Close",
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Height = 44,
            CornerRadius = new CornerRadius(100),
            Background = new SolidColorBrush(Color.FromArgb(20, 255, 255, 255)),
            Foreground = new SolidColorBrush(Microsoft.UI.Colors.White),
            FontSize = 14,
            Margin = new Thickness(0, 8, 0, 0)
        };
        customCloseBtn.Click += (_, _) => Hide();

        var mainStack = new StackPanel
        {
            MinWidth = 360,
            Spacing = 4,
            Children = { avatar, titleText, urlText, detailsCard, deleteBtn, customCloseBtn }
        };

        Content = new Border
        {
            Background = (Brush)Application.Current.Resources["CardSurfaceBrush"],
            BorderBrush = (Brush)Application.Current.Resources["CardBorderBrush"],
            BorderThickness = new Thickness(1),
            CornerRadius = new CornerRadius(24),
            Padding = new Thickness(32, 32, 32, 24),
            Child = mainStack
        };
    }

    private static StackPanel BuildFieldRow(string label, string value, Action onCopy)
    {
        var stack = new StackPanel { Spacing = 4 };
        stack.Children.Add(new TextBlock { Text = label, FontSize = 11, Foreground = (Brush)Application.Current.Resources["TextSecondaryBrush"] });

        var row = new Grid();
        row.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(1, GridUnitType.Star) });
        row.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });

        var valueText = new TextBlock { Text = value, FontSize = 14, Foreground = (Brush)Application.Current.Resources["TextPrimaryBrush"], VerticalAlignment = VerticalAlignment.Center, TextTrimming = TextTrimming.CharacterEllipsis };
        var copyBtn = new Button
        {
            Content = new FontIcon { Glyph = "\uE8C8", FontFamily = new FontFamily("Segoe MDL2 Assets"), FontSize = 14, Foreground = (Brush)Application.Current.Resources["BrandPrimaryBrush"] },
            Background = new SolidColorBrush(Microsoft.UI.Colors.Transparent),
            Width = 32, Height = 32,
            Padding = new Thickness(0)
        };
        copyBtn.Click += (_, _) => onCopy();

        Grid.SetColumn(valueText, 0);
        Grid.SetColumn(copyBtn, 1);
        row.Children.Add(valueText);
        row.Children.Add(copyBtn);
        stack.Children.Add(row);
        return stack;
    }
}

