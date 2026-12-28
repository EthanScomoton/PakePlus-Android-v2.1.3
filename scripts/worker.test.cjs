'use strict'
const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const os = require('node:os')
const path = require('node:path')
const { spawnSync } = require('node:child_process')
const sharp = require('sharp')

const project = path.join(__dirname, '..')
const res = 'app/src/main/res'
const assets = 'app/src/main/assets'
const manifest = 'app/src/main/AndroidManifest.xml'
const app = assets + '/app.json'
const strings = res + '/values/strings.xml'
const build = 'app/build.gradle.kts'

function fixture(t) {
    const root = fs.mkdtempSync(path.join(os.tmpdir(), 'Pake Plus 测试-'))
    t.after(() => fs.rmSync(root, { recursive: true, force: true }))
    const file = relative => path.join(root, relative)
    const put = (relative, data) => {
        fs.mkdirSync(path.dirname(file(relative)), { recursive:true })
        fs.writeFileSync(file(relative), data)
    }
    const read = name => fs.readFileSync(file(name), 'utf8')
    for (const f of [app, strings, build, manifest, 'app-icon.png', 'scripts/ppworker.cjs', 'scripts/worker-utils.cjs']) {
        put(f, fs.readFileSync(path.join(project, f)))
    }
    const settings = JSON.parse(fs.readFileSync(path.join(project,'scripts/ppconfig.json')))
    put('scripts/www/index.html', '<!doctype html><title>Test</title>')
    put('scripts/www/folder with space/script.js', 'window.demo = 1')
    put('res/keep.txt', 'untouched')
    put(assets+'/vConsole.js', 'optional')
    put(assets+'/index.html', 'original')
    put('job.env','KEEP_ME=existing-private-value\n')
    const run = (override={}, success=true, env=file('job.env')) => {
        const cfg = { ...settings, android:{ ...settings.android, ...override } }
        put('scripts/ppconfig.json',JSON.stringify(cfg))
        const result = spawnSync(process.execPath,[file('scripts/ppworker.cjs')],{
            cwd:os.tmpdir(),encoding:'utf8',timeout:30000,
            env:{...process.env,GITHUB_ENV:env,NODE_PATH:path.join(project,'node_modules')},
        })
        assert.ifError(result.error)
        assert.equal(result.status,success ? 0 : 1,result.stdout+result.stderr)
        assert.doesNotMatch(result.stdout+result.stderr,/existing-private-value/)
        return result
    }
    return {file,put,read,run,settings}
}

test('real config, five icon densities, repeated run, scratch and optional assets survive',async t=>{
    const {file,read,run,settings}=fixture(t)
    run()
    const result=run()
    assert.match(result.stdout,/0 files changed/)
    const parsed=JSON.parse(read(app))
    assert.equal(parsed.debug,settings.android.debug)
    assert.equal(parsed.webUrl, settings.android.isHtml?'file:///android_asset/pp-web/index.html':settings.android.webUrl)
    assert.equal(read('res/keep.txt'),'untouched')
    assert.equal(read(assets+'/vConsole.js'),'optional')
    assert.equal(read(assets+'/index.html'),'original')
    for(const [base,px] of Object.entries({mdpi:108,hdpi:162,xhdpi:216,xxhdpi:324,xxxhdpi:432})) {
        for (const layer of ['foreground','background']) {
            const icon=file(res+'/mipmap-'+base+'/ic_launcher_'+layer+'.png')
            const info=await sharp(icon).metadata()
            assert.deepEqual([info.width,info.height,info.format],[px,px,'png'])
        }
    }
})

test('escaping, multiline environment values, offline and network settings switch in both directions',t=>{
    const {file,read,run,settings}=fixture(t)
    const title='@研发 A&B <测试> "a" $1 100%'
    settings.phone.webview.userAgent='My app "mobile" / 1.2'
    run({id:'cn.example.Client',version:'3.4.5',showName:title,isHtml:true,debug:true,safeArea:'fullscreen',
        pubBody:'line one\r\nUNRELATED=value\nline three'})
    assert.equal(JSON.parse(read(app)).name,title)
    assert.ok(read(strings).includes('A&amp;B &lt;测试&gt;'))
    assert.ok(read(strings).includes('$1'))
    assert.ok(read(build).includes('applicationId = "cn.example.Client"'))
    assert.ok(read(build).includes('versionName = "3.4.5"'))
    const match=read('job.env').match(/PUBBODY<<(PP_[^\n]+)\n([\s\S]*?)\n\1\n/)
    assert.equal(match[2],'line one\nUNRELATED=value\nline three')
    assert.equal(JSON.parse(read(app)).fullScreen,true)
    assert.equal(read(assets+'/pp-web/folder with space/script.js'),'window.demo = 1')
    const url='https://example.org/a?x=1&b=3'
    run({isHtml:false,webUrl:url,debug:false,safeArea:'bottom'})
    const config=JSON.parse(read(app))
    assert.equal(config.webUrl,url)
    assert.equal(config.safeArea,'bottom')
    assert.ok(read(manifest).includes('android:usesCleartextTraffic="false"'))
    run({isHtml:false,webUrl:'http://example.org/'})
    assert.ok(read(manifest).includes('android:usesCleartextTraffic="true"'))
    assert.equal(config.userAgent,settings.phone.webview.userAgent)
    assert.equal(config.debug,false)
    assert.equal(config.fullScreen,false)
    assert.ok(!fs.existsSync(file(assets+'/pp-web/index.html')))
    run({isHtml:true,safeArea:'all'})
    assert.ok(read(manifest).includes('android:usesCleartextTraffic="false"'))
    assert.equal(JSON.parse(read(app)).safeArea,'all')
    assert.ok(fs.existsSync(file(assets+'/pp-web/index.html')))
})

test('invalid settings stop before touching project files',t=>{
    const {run,read,file}=fixture(t)
    const original=[read(app),read(strings),read(build),read('job.env')]
    for (const bad of [{name:'a\nb'}, {id:'not a package'}, {safeArea:'bad'}, {output:'..'}, {copyTo:'app'},
        {input:'../outside.png'}, {version:'1";'}, {debug:'false'}, {webUrl:'file:///tmp/a'},
        {webUrl:'javascript:void(0)'}, {webUrl:'https://user@example.org/'}]) {
        run({isHtml:false,...bad},false)
        assert.deepEqual([read(app),read(strings),read(build),read('job.env')],original)
    }
    fs.unlinkSync(file('scripts/www/index.html'))
    run({isHtml:true},false)
    assert.deepEqual([read(app),read(strings),read(build),read('job.env')],original)
})

test('preserve edited generated files and reject symbolic links',t=>{
    const {file,put,read,run}=fixture(t)
    run({isHtml:true})
    put(assets+'/pp-web/index.html','edited')
    run({isHtml:false},false)
    assert.equal(read(assets+'/pp-web/index.html'),'edited')
    put(assets+'/pp-web/index.html',read('scripts/www/index.html'))
    run({isHtml:false})
    fs.symlinkSync(file('job.env'),file('linked-icon.png'),'file')
    run({input:'linked-icon.png',isHtml:false},false)
    assert.equal(read('res/keep.txt'),'untouched')
})

test('late environment failure rolls back all changed files',t=>{
    const {file,read,run}=fixture(t)
    const before=[read(app),read(build),read(strings)]
    run({showName:'New name',isHtml:true},false,file('scripts'))
    assert.deepEqual([read(app),read(build),read(strings)],before)
    assert.ok(!fs.existsSync(file(assets+'/pp-web/index.html')))
    assert.ok(!fs.existsSync(file(res+'/mipmap-mdpi/ic_launcher_background.png')))
})

test('reject hidden inputs and private or empty web files without mutating the app',t=>{
    const {file,read,run,put}=fixture(t)
    const before=read(app)
    put('.github/logo.png',fs.readFileSync(file('app-icon.png')))
    run({input:'.github/logo.png'},false)
    put('scripts/www/nested/private.p12','test')
    run({isHtml:true},false)
    fs.unlinkSync(file('scripts/www/nested/private.p12'))
    put('scripts/www/index.html','   ')
    run({isHtml:true},false)
    assert.equal(read(app),before)
})
