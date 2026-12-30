const sharp = require('sharp');
const pngToIco = require('png-to-ico').default;
const fs = require('fs');

async function convert() {
    try {
        const pngBuffer = await sharp('icon.svg')
            .resize(256, 256)
            .png()
            .toBuffer();
        
        fs.writeFileSync('icon.png', pngBuffer);
        
        const icoBuffer = await pngToIco('icon.png');
        
        fs.writeFileSync('OneAuth win app/OneAuth/OneAuth.ico', icoBuffer);
        console.log('Successfully created OneAuth.ico');
    } catch (err) {
        console.error(err);
    }
}

convert();
