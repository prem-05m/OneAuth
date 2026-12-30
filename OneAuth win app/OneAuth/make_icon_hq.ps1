Add-Type -AssemblyName System.Drawing

$sizes = @(256, 128, 64, 48, 32, 24, 16)
$images = @()

foreach ($size in $sizes) {
    $bmp = New-Object System.Drawing.Bitmap $size, $size
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    
    $g.Clear([System.Drawing.Color]::Transparent)
    
    $scale = $size / 256.0
    $g.ScaleTransform($scale, $scale)
    
    $brush = New-Object System.Drawing.SolidBrush([System.Drawing.ColorTranslator]::FromHtml('#10B981'))
    
    # Top circle
    $g.FillEllipse($brush, 78, 40, 100, 100)
    
    # Bottom stem
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $path.AddLine(110.0, 110.0, 146.0, 110.0)
    $path.AddLine(146.0, 110.0, 166.0, 200.0)
    $path.AddArc(90.0, 180.0, 76.0, 40.0, 0.0, 180.0)
    $path.AddLine(90.0, 200.0, 110.0, 110.0)
    $path.CloseFigure()
    
    $g.FillPath($brush, $path)
    
    $ms = New-Object System.IO.MemoryStream
    $bmp.Save($ms, [System.Drawing.Imaging.ImageFormat]::Png)
    $images += $ms
    $g.Dispose()
    $bmp.Dispose()
}

$fs = New-Object System.IO.FileStream('OneAuth.ico', [System.IO.FileMode]::Create)
$bw = New-Object System.IO.BinaryWriter($fs)

$bw.Write([uint16]0)
$bw.Write([uint16]1)
$bw.Write([uint16]$sizes.Length)

$offset = 6 + 16 * $sizes.Length
for ($i = 0; $i -lt $sizes.Length; $i++) {
    $s = $sizes[$i]
    if ($s -eq 256) { $bw.Write([byte]0); $bw.Write([byte]0) }
    else { $bw.Write([byte]$s); $bw.Write([byte]$s) }
    
    $bw.Write([byte]0)
    $bw.Write([byte]0)
    $bw.Write([uint16]1)
    $bw.Write([uint16]32)
    $bw.Write([uint32]$images[$i].Length)
    $bw.Write([uint32]$offset)
    
    $offset += $images[$i].Length
}

for ($i = 0; $i -lt $sizes.Length; $i++) {
    $images[$i].WriteTo($fs)
    $images[$i].Dispose()
}

$bw.Close()
$fs.Close()
