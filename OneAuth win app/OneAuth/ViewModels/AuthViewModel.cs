using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using Microsoft.UI.Dispatching;
using OneAuth.Data;
using OneAuth.Models;
using OneAuth.Security;
using System.Collections.ObjectModel;

namespace OneAuth.ViewModels;

public partial class TotpCardState : ObservableObject
{
    public TotpAccountUi Account { get; }

    [ObservableProperty]
    private string _code = "------";

    [ObservableProperty]
    private int _secondsRemaining = 30;

    public TotpCardState(TotpAccountUi account) => Account = account;

    public void Refresh()
    {
        Code = TotpEngine.GenerateTotp(Account.Secret, Account.Period, Account.Digits, Account.Algorithm);
        SecondsRemaining = TotpEngine.GetSecondsRemaining(Account.Period);
    }
}

public partial class AuthViewModel : ObservableObject
{
    private readonly TotpRepository _repo;
    private readonly DispatcherQueue _dispatcher;
    private DispatcherQueueTimer? _timer;

    [ObservableProperty]
    private ObservableCollection<TotpCardState> _cards = [];

    [ObservableProperty]
    private bool _isLoading = true;

    [ObservableProperty]
    private string? _snackbarMessage;

    public AuthViewModel(TotpRepository repo, DispatcherQueue dispatcher)
    {
        _repo = repo;
        _dispatcher = dispatcher;
    }

    public async Task LoadAsync()
    {
        IsLoading = true;
        var accounts = await _repo.GetAllAsync();
        _dispatcher.TryEnqueue(() =>
        {
            Cards.Clear();
            foreach (var account in accounts)
            {
                var card = new TotpCardState(account);
                try { card.Refresh(); } catch (Exception ex) { ShowSnackbar("Refresh Failed: " + ex.Message); Console.WriteLine("TOTP Refresh Error: " + ex); }
                Cards.Add(card);
            }
            IsLoading = false;
        });
        StartTimer();
    }

    private void StartTimer()
    {
        _timer?.Stop();
        _timer = _dispatcher.CreateTimer();
        _timer.Interval = TimeSpan.FromMilliseconds(500);
        _timer.Tick += (_, _) =>
        {
            foreach (var card in Cards)
                try { card.Refresh(); } catch (Exception ex) { ShowSnackbar("Refresh Failed: " + ex.Message); Console.WriteLine("TOTP Refresh Error: " + ex); }
        };
        _timer.Start();
    }

    [RelayCommand]
    public async Task AddTotpAccountAsync(AddTotpArgs args)
    {
        await _repo.InsertAsync(args.Provider, args.Account, args.Secret, args.Algorithm, args.Digits, args.Period);
        await LoadAsync();
        ShowSnackbar("Account added successfully");
    }

    [RelayCommand]
    public async Task DeleteAccountAsync(string id)
    {
        await _repo.DeleteAsync(id);
        _dispatcher.TryEnqueue(() =>
        {
            var card = Cards.FirstOrDefault(c => c.Account.Id == id);
            if (card != null) Cards.Remove(card);
        });
        ShowSnackbar("Account deleted");
    }

    public async Task UpdateAccountAsync(string id, string providerName, string accountName)
    {
        await _repo.UpdateAsync(id, providerName, accountName);
        // Reload to reflect name changes on the cards
        await LoadAsync();
        ShowSnackbar("Account updated");
    }

    public void ShowSnackbar(string message)
    {
        _dispatcher.TryEnqueue(() => SnackbarMessage = message);
    }

    public void StopTimer() => _timer?.Stop();
}

public record AddTotpArgs(string Provider, string Account, string Secret, string Algorithm, int Digits, long Period);


