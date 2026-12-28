'use strict'
const fs = require('node:fs')
const sharp = require('sharp')
const { config, install, local, read, replaceOne, webBundle } = require('./worker-utils.cjs')

const resources = 'app/src/main/res'
const assets = 'app/src/main/assets'
const gradle = 'app/build.gradle.kts'
const manifest = 'app/src/main/AndroidManifest.xml'
const strings = resources + '/values/strings.xml'

function androidString(value) {
    return value.replace(/\\/g, '\\\\').replace(/['"]/g, char => '\\' + char)
        .replace(/^[?@]/, char => '\\' + char)
        .replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;')
}

async function icons(files, cfg) {
    const input = fs.readFileSync(local(cfg.input ?? cfg.icon ?? 'app-icon.png'))
    const meta = await sharp(input).metadata()
    if (!['png', 'jpeg', 'webp'].includes(meta.format)) throw new Error('Expected a PNG, JPEG or WebP icon')
    for (const [density, scale] of Object.entries({mdpi:1, hdpi:1.5, xhdpi:2, xxhdpi:3, xxxhdpi:4})) {
        const folder = resources + '/mipmap-' + density + '/'
        const size = 108 * scale
        const fg = Math.round(66 * scale)
        const background = { r: 0, g: 0, b: 0, alpha: 0 }
        const canvas = color => sharp({create:{width:size,height:size,channels:4,background:color}})
        const image = await sharp(input).rotate().resize(fg,fg,{fit:'contain',background}).png().toBuffer()
        files.set(folder + 'ic_launcher_background.png', await canvas('#ffffff').png().toBuffer())
        files.set(folder + 'ic_launcher_foreground.png', await canvas(background)
            .composite([{input:image, gravity:'centre'}]).png().toBuffer())
    }
}

async function main() {
    const cfg = config('android')
    if (!/^[a-zA-Z][a-zA-Z0-9_]*(?:\.[a-zA-Z][a-zA-Z0-9_]*)+$/.test(cfg.id)) {
        throw new Error('Invalid Android applicationId')
    }
    // Older generators specify a scratch folder. It is never created or removed.
    for (const [key, expected] of [['output','res'],['copyTo',resources],['androidResDir',resources]]) {
        if (cfg[key] !== undefined && local(cfg[key]) !== local(expected)) throw new Error('Unexpected ' + key)
    }
    const files = new Map()
    const existing = JSON.parse(read(assets + '/app.json'))
    const runtime = {
        ...existing,
        name: cfg.showName,
        version: cfg.version,
        webUrl: cfg.isHtml ? 'file:///android_asset/pp-web/index.html' : cfg.webUrl,
        userAgent: cfg.userAgent,
        debug: cfg.debug,
        safeArea: cfg.safeArea,
        fullScreen: cfg.safeArea === 'fullscreen',
    }
    files.set(assets + '/app.json', JSON.stringify(runtime, null, 4) + '\n')
    files.set(strings, replaceOne(read(strings), /<string name="app_name"[^>]*>[\s\S]*?<\/string>/g,
        () => '<string name="app_name" formatted="false">' + androidString(cfg.showName) + '</string>'))
    files.set(manifest, replaceOne(read(manifest), /android:usesCleartextTraffic="(?:true|false)"/g,
        () => 'android:usesCleartextTraffic="' + cfg.webUrl.startsWith('http://') + '"'))
    const withID = replaceOne(read(gradle), /^(\s*applicationId\s*=\s*)"[^"]*"/gm,
        (_, prefix) => prefix + JSON.stringify(cfg.id))
    files.set(gradle, replaceOne(withID, /^(\s*versionName\s*=\s*)"[^"]*"/gm,
        (_, prefix) => prefix + JSON.stringify(cfg.version)))
    webBundle(files, assets + '/pp-web', cfg.isHtml)
    await icons(files, cfg)
    const count = install(files, cfg)
    console.log('Android preparation complete (' + count + ' files changed)')
}

main().catch(error => {
    console.error('Android preparation failed:', error.message)
    process.exitCode = 1
})
