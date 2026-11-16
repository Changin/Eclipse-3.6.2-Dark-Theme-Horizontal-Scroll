# Crop a region of a PNG and scale it up (nearest neighbour) for close inspection.
param(
    [Parameter(Mandatory = $true)][string]$Image,
    [Parameter(Mandatory = $true)][string]$Out,
    [int]$X, [int]$Y, [int]$W, [int]$H, [int]$Zoom = 3
)
Add-Type -AssemblyName System.Drawing
$src = New-Object System.Drawing.Bitmap $Image
try {
    $dst = New-Object System.Drawing.Bitmap ($W * $Zoom), ($H * $Zoom)
    $g = [System.Drawing.Graphics]::FromImage($dst)
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
    $g.DrawImage($src, (New-Object System.Drawing.Rectangle 0, 0, ($W * $Zoom), ($H * $Zoom)),
        (New-Object System.Drawing.Rectangle $X, $Y, $W, $H), [System.Drawing.GraphicsUnit]::Pixel)
    $g.Dispose()
    $dst.Save($Out, [System.Drawing.Imaging.ImageFormat]::Png)
    $dst.Dispose()
} finally { $src.Dispose() }
