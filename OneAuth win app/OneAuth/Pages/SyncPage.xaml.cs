using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media.Imaging;
using Microsoft.UI.Xaml.Navigation;
using OneAuth.Services;
using QRCoder;
using System;
using System.Net;
using System.Net.Sockets;
using System.Security.Cryptography;
using System.Text.Json;
using System.Threading.Tasks;
using Windows.Storage.Streams;

namespace OneAuth.Pages;

public sealed partial class SyncPage : Page
{
    private LocalSyncServer? _syncServer;
    private byte[] _sharedKey;

    // Used to bridge the button clicks back to the server's async wait
    private TaskCompletionSource<bool>? _syncRequestTcs;

    public SyncPage()
    {
        this.InitializeComponent();
        _sharedKey = new byte[32];
        RandomNumberGenerator.Fill(_sharedKey);
    }

    protected override void OnNavigatedTo(NavigationEventArgs e)
    {
        base.OnNavigatedTo(e);
        StartServer();
    }

    protected override void OnNavigatedFrom(NavigationEventArgs e)
    {
        base.OnNavigatedFrom(e);
        LocalSyncServer.OnSyncRequestReceived -= LocalSyncServer_OnSyncRequestReceived;
        LocalSyncServer.SyncCompleted -= LocalSyncServer_SyncCompleted;
        _syncServer?.Dispose();

        // Dismiss any pending overlay if navigating away
        _syncRequestTcs?.TrySetResult(false);
    }

    private async void StartServer()
    {
        _syncServer = new LocalSyncServer(_sharedKey);
        _syncServer.Start();

        LocalSyncServer.OnSyncRequestReceived += LocalSyncServer_OnSyncRequestReceived;
        LocalSyncServer.SyncCompleted += LocalSyncServer_SyncCompleted;

        GenerateAndShowQrCode();
    }

    // ─── Custom overlay: called from the server background thread ───────────
    private async Task<bool> LocalSyncServer_OnSyncRequestReceived(int authCount, int passCount)
    {
        _syncRequestTcs = new TaskCompletionSource<bool>();

        // Show overlay on the UI thread
        DispatcherQueue.TryEnqueue(() =>
        {
            OverlayAuthCount.Text = authCount.ToString();
            OverlayPassCount.Text = passCount.ToString();
            OverlaySubtitle.Text = $"Your mobile device wants to transfer {authCount} authenticator{(authCount != 1 ? "s" : "")} and {passCount} password{(passCount != 1 ? "s" : "")} to this PC.";
            SyncRequestOverlay.Visibility = Visibility.Visible;
        });

        // Block the server thread until Accept or Decline is clicked
        return await _syncRequestTcs.Task;
    }

    private void AcceptBtn_Click(object sender, RoutedEventArgs e)
    {
        SyncRequestOverlay.Visibility = Visibility.Collapsed;
        _syncRequestTcs?.TrySetResult(true);
        _syncRequestTcs = null;
    }

    private void DeclineBtn_Click(object sender, RoutedEventArgs e)
    {
        SyncRequestOverlay.Visibility = Visibility.Collapsed;
        _syncRequestTcs?.TrySetResult(false);
        _syncRequestTcs = null;

        // Show declined panel
        QrPanel.Visibility = Visibility.Collapsed;
        DeclinedPanel.Visibility = Visibility.Visible;
    }

    // ─── Sync completed (accepted + imported) ───────────────────────────────
    private void LocalSyncServer_SyncCompleted()
    {
        DispatcherQueue.TryEnqueue(() =>
        {
            QrPanel.Visibility = Visibility.Collapsed;
            SuccessPanel.Visibility = Visibility.Visible;
        });
    }


    // ─── QR Code generation ──────────────────────────────────────────────────
    private async void GenerateAndShowQrCode()
    {
        var ip = GetLocalIpAddress();
        var port = _syncServer!.Port;
        var secretBase64 = Convert.ToBase64String(_sharedKey);
        
        var json = JsonSerializer.Serialize(new {
            ip = ip,
            port = port,
            secret = secretBase64
        });
        
        using var qrGenerator = new QRCodeGenerator();
        using var qrCodeData = qrGenerator.CreateQrCode(json, QRCodeGenerator.ECCLevel.Q);
        using var qrCode = new PngByteQRCode(qrCodeData);
        var qrCodeImage = qrCode.GetGraphic(20);
        
        using var stream = new InMemoryRandomAccessStream();
        using (var writer = new DataWriter(stream.GetOutputStreamAt(0)))
        {
            writer.WriteBytes(qrCodeImage);
            await writer.StoreAsync();
        }
        
        var bitmap = new BitmapImage();
        await bitmap.SetSourceAsync(stream);
        QrImage.Source = bitmap;
    }

    private string GetLocalIpAddress()
    {
        try 
        {
            using (Socket socket = new Socket(AddressFamily.InterNetwork, SocketType.Dgram, 0))
            {
                socket.Connect("8.8.8.8", 65530);
                IPEndPoint? endPoint = socket.LocalEndPoint as IPEndPoint;
                if (endPoint != null)
                {
                    return endPoint.Address.ToString();
                }
            }
        } 
        catch 
        {
            // fallback if offline
        }
        
        var host = Dns.GetHostEntry(Dns.GetHostName());
        foreach (var ip in host.AddressList)
        {
            if (ip.AddressFamily == System.Net.Sockets.AddressFamily.InterNetwork)
            {
                string ipStr = ip.ToString();
                if (ipStr.StartsWith("192.168.") || ipStr.StartsWith("10.") || ipStr.StartsWith("172."))
                {
                    return ipStr;
                }
            }
        }

        foreach (var ip in host.AddressList)
        {
            if (ip.AddressFamily == System.Net.Sockets.AddressFamily.InterNetwork)
            {
                return ip.ToString();
            }
        }
        return "127.0.0.1";
    }
}
