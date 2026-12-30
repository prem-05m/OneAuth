using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using Microsoft.UI.Dispatching;
using OneAuth.Data;
using OneAuth.Models;
using System.Collections.ObjectModel;

namespace OneAuth.ViewModels;

public partial class PasswordViewModel : ObservableObject
{
    private readonly PasswordRepository _repo;
    private readonly DispatcherQueue _dispatcher;

    [ObservableProperty]
    private ObservableCollection<PasswordEntryUi> _entries = [];

    [ObservableProperty]
    private bool _isLoading = true;

    [ObservableProperty]
    private string? _snackbarMessage;

    public PasswordViewModel(PasswordRepository repo, DispatcherQueue dispatcher)
    {
        _repo = repo;
        _dispatcher = dispatcher;
    }

    public async Task LoadAsync()
    {
        IsLoading = true;
        var entries = await _repo.GetAllAsync();
        _dispatcher.TryEnqueue(() =>
        {
            Entries.Clear();
            foreach (var entry in entries)
                Entries.Add(entry);
            IsLoading = false;
        });
    }

    [RelayCommand]
    public async Task AddPasswordEntryAsync(AddPasswordArgs args)
    {
        await _repo.InsertAsync(args.Title, args.ProviderId, args.Username, args.Password, args.Notes, args.WebsiteUrl, args.Tags);
        await LoadAsync();
        ShowSnackbar("Password saved");
    }

    [RelayCommand]
    public async Task DeleteEntryAsync(string id)
    {
        await _repo.DeleteAsync(id);
        _dispatcher.TryEnqueue(() =>
        {
            var entry = Entries.FirstOrDefault(e => e.Id == id);
            if (entry != null) Entries.Remove(entry);
        });
        ShowSnackbar("Entry deleted");
    }

    public async Task UpdateEntryAsync(string id, string title, string username,
        string password, string? notes, string? websiteUrl)
    {
        await _repo.UpdateAsync(id, title, username, password, notes, websiteUrl);
        _dispatcher.TryEnqueue(() =>
        {
            var entry = Entries.FirstOrDefault(e => e.Id == id);
            if (entry == null) return;
            entry.Title      = title;
            entry.Username   = username;
            entry.Password   = password;
            entry.Notes      = notes;
            entry.WebsiteUrl = websiteUrl;
        });
        ShowSnackbar("Entry updated");
    }

    public void ShowSnackbar(string message)
    {
        _dispatcher.TryEnqueue(() => SnackbarMessage = message);
    }
}

public record AddPasswordArgs(string Title, string ProviderId, string Username, string Password, string? Notes, string? WebsiteUrl, List<string> Tags);
