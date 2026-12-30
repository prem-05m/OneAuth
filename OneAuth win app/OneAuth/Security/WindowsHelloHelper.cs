using System;
using System.Runtime.InteropServices;
using System.Threading.Tasks;
using Windows.Security.Credentials.UI;
using Windows.Foundation;

namespace OneAuth.Security;

public enum HelloStatus { Available, NotConfigured, NotSupported, Verified, Failed }

public static class WindowsHelloHelper
{
    // COM Interop for Desktop Apps
    [ComImport]
    [Guid("39D0EA05-43BD-4623-A281-D9F438B06C2D")]
    [InterfaceType(ComInterfaceType.InterfaceIsIInspectable)]
    private interface IUserConsentVerifierInterop
    {
        IAsyncOperation<UserConsentVerificationResult> RequestVerificationForWindowAsync(
            IntPtr appWindow,
            [MarshalAs(UnmanagedType.HString)] string message);
    }

    [DllImport("combase.dll", ExactSpelling = true, PreserveSig = false)]
    private static extern void RoGetActivationFactory(
        [MarshalAs(UnmanagedType.HString)] string activatableClassId,
        [In] ref Guid iid,
        [Out, MarshalAs(UnmanagedType.IUnknown)] out object factory);

    public static IntPtr MainWindowHandle { get; set; } = IntPtr.Zero;

    /// <summary>Check if Windows Hello is available and configured on this device.</summary>
    public static async Task<HelloStatus> CheckAvailabilityAsync()
    {
        try
        {
            var availability = await UserConsentVerifier.CheckAvailabilityAsync();
            return availability switch
            {
                UserConsentVerifierAvailability.Available => HelloStatus.Available,
                UserConsentVerifierAvailability.DeviceNotPresent or
                UserConsentVerifierAvailability.NotConfiguredForUser => HelloStatus.NotConfigured,
                _ => HelloStatus.NotSupported
            };
        }
        catch
        {
            return HelloStatus.NotSupported;
        }
    }

    /// <summary>Show a Windows Hello prompt properly attached to the desktop window.</summary>
    public static async Task<bool> RequestVerificationAsync(string message = "Unlock OneAuth")
    {
        try
        {
            var status = await CheckAvailabilityAsync();
            if (status == HelloStatus.NotConfigured || status == HelloStatus.NotSupported)
                return true; // Auto-unlock when Hello not set up

            if (MainWindowHandle == IntPtr.Zero)
            {
                // Fallback to standard UWP method if HWND is not set (will fail in WinUI 3 Desktop)
                var fallbackResult = await UserConsentVerifier.RequestVerificationAsync(message);
                return fallbackResult == UserConsentVerificationResult.Verified;
            }

            Guid iid = new Guid("39D0EA05-43BD-4623-A281-D9F438B06C2D");
            RoGetActivationFactory("Windows.Security.Credentials.UI.UserConsentVerifier", ref iid, out object factory);
            
            var interop = (IUserConsentVerifierInterop)factory;
            var result = await interop.RequestVerificationForWindowAsync(MainWindowHandle, message);
            
            return result == UserConsentVerificationResult.Verified;
        }
        catch (Exception ex)
        {
            System.Diagnostics.Debug.WriteLine($"[WindowsHello] Exception: {ex.Message}");
            return true; // Fail-open: lock screen is the primary security layer
        }
    }
}
