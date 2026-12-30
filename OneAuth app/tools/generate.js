const fs = require('fs');
const path = require('path');
const simpleIcons = require('simple-icons');
const svg2vectordrawable = require('svg2vectordrawable');

const providers = {
    github: 'github', gitlab: 'gitlab', bitbucket: 'bitbucket', vercel: 'vercel',
    netlify: 'netlify', render: 'render', heroku: 'heroku', digitalocean: 'digitalocean',
    cloudflare: 'cloudflare', firebase: 'firebase', mongodbatlas: 'mongodb', supabase: 'supabase',
    google: 'google', facebook: 'facebook', instagram: 'instagram', twitter: 'x',
    linkedin: 'linkedin', reddit: 'reddit', pinterest: 'pinterest', tiktok: 'tiktok',
    youtube: 'youtube', twitch: 'twitch', quora: 'quora', medium: 'medium',
    microsoft: 'microsoft', notion: 'notion', slack: 'slack', discord: 'discord',
    zoom: 'zoom', trello: 'trello', asana: 'asana', clickup: 'clickup', figma: 'figma',
    canva: 'canva', adobe: 'adobe', dropbox: 'dropbox', box: 'box', openai: 'openai',
    paypal: 'paypal', stripe: 'stripe', amazon: 'amazon', ebay: 'ebay',
    spotify: 'spotify', netflix: 'netflix', steam: 'steam', epicgames: 'epicgames',
    roblox: 'roblox', airbnb: 'airbnb', booking: 'bookingdotcom', uber: 'uber'
};

const outputDir = path.join(__dirname, '..', 'app', 'src', 'main', 'res', 'drawable');

if (!fs.existsSync(outputDir)) {
    fs.mkdirSync(outputDir, { recursive: true });
}

async function run() {
    for (const [id, slug] of Object.entries(providers)) {
        // Convert slug to simple-icons naming: 'github' -> 'siGithub'
        // special cases: 'bookingdotcom' -> 'siBookingdotcom', 'x' -> 'siX'
        const varName = 'si' + slug.charAt(0).toUpperCase() + slug.slice(1);
        let icon = simpleIcons[varName];
        if (!icon) {
            // fallback: find case-insensitive
            const key = Object.keys(simpleIcons).find(k => k.toLowerCase() === varName.toLowerCase());
            if (key) icon = simpleIcons[key];
        }
        if (icon) {
            try {
                const xmlCode = await svg2vectordrawable(icon.svg, {
                    floatPrecision: 2,
                    strict: false,
                    fillBlack: true,
                    xmlTag: true
                });
                const outputPath = path.join(outputDir, `ic_provider_${id}.xml`);
                
                // Replace default black fill with white so we can tint it later if needed, or leave it. 
                // We'll replace fill="#000000" or similar with fill="#FFFFFF"
                let modifiedXml = xmlCode.replace(/fill="#[a-fA-F0-9]+"/g, 'fill="#FFFFFF"');
                
                fs.writeFileSync(outputPath, modifiedXml);
                console.log(`Generated ic_provider_${id}.xml`);
            } catch (e) {
                console.error(`Error generating ${id}:`, e);
            }
        } else {
            console.log(`Icon not found for slug: ${slug}`);
        }
    }
}

run();
