// Rehearses scripts/move-quest-progress.sh (the 0.14.0 upgrade) on a throwaway server: a player gets BetonQuest progress
// under the old package `mobsquad`, the server stops, the script moves it, and after a restart with the package renamed
// `mobbits` the player still has all of it. Needs sqlite3 and BetonQuest.jar in MB_TEST_JARS (see harness.mjs).
//   node quest-move.mjs <26.1.2|26.2|26.3>
import { execFileSync, spawnSync } from 'node:child_process'
import { existsSync, mkdirSync, renameSync, writeFileSync } from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { bot, check, freshServer, jar, quit, section, Server, sleep, summary } from './harness.mjs'

const MC = process.argv[2] ?? '26.2'
const SCRIPT = path.join(path.dirname(fileURLToPath(import.meta.url)), '../scripts/move-quest-progress.sh')
const dir = freshServer('questmove', { paper: jar(`paper-${MC}.jar`),
  plugins: [jar('ViaVersion.jar'), jar('ViaBackwards.jar'), jar('PlaceholderAPI.jar'), jar('BetonQuest.jar')] })
const packs = path.join(dir, 'plugins/BetonQuest/QuestPackages')
const pack = 'journal:\n  note: "A note from the Ranger"\nobjectives:\n  far: "location 100000;-60;100000;testworld 1"\n'
mkdirSync(path.join(packs, 'mobsquad'), { recursive: true })
writeFileSync(path.join(packs, 'mobsquad/package.yml'), pack)
const s = new Server({ dir })
const say = async c => (await s.ask(c, 800)).join(' ')
const progress = async () => [await say('bq tag Wrangler'), await say('bq point Wrangler'), await say('bq journal Wrangler'),
  await say('bq objective Wrangler')].join(' || ')
const move = () => spawnSync('sh', [SCRIPT, dir], { encoding: 'utf8' })
let failed = 1
try {
  section('progress under the old package')
  await s.start()
  let me = await bot('Wrangler', { physics: MC !== '26.3' })
  await sleep(1500)
  await say('bq tag Wrangler add mobsquad>kept_fox')
  await say('bq point Wrangler add mobsquad>stars 3')
  await say('bq journal Wrangler add mobsquad>note')
  await say('bq objective Wrangler add mobsquad>far')
  const before = await progress()
  check('the player has a tag, points, a journal entry and an objective under mobsquad',
    ['kept_fox', 'stars', 'note', 'far'].every(w => new RegExp('mobsquad.' + w).test(before)), before)
  await s.ask('kick Wrangler', 300); await quit(me)

  section('the script')
  const db = path.join(dir, 'plugins/BetonQuest/database.db')
  const running = move()
  check('it refuses while the server is running', running.status === 4 && !existsSync(db + '.before-mobbits'), running.stdout + running.stderr)
  await s.stop()
  const out = move()
  console.log(out.stdout.trim().split('\n').map(l => '    ' + l).join('\n'))
  check('it runs on the stopped server', out.status === 0, out.stderr)
  check('it backed the database up first', existsSync(db + '.before-mobbits'))
  const left = execFileSync('sh', ['-c', `sqlite3 "${db}" .dump | grep -ci "'mobsquad[>.]" || true`], { encoding: 'utf8' }).trim()
  check('nothing stored starts with the old package', left === '0', left)
  const again = move()
  check('a second run changes nothing and keeps the backup', again.status === 3, again.stdout + again.stderr)

  section('progress under the new package')
  renameSync(path.join(packs, 'mobsquad'), path.join(packs, 'mobbits'))
  await s.start()
  me = await bot('Wrangler', { physics: MC !== '26.3' })
  await sleep(2000)
  const after = await progress()
  check('the tag moved', /mobbits.kept_fox/.test(after), after)
  check('the points moved, still 3', /mobbits.stars\D+3\b/.test(after), after)
  check('the journal entry moved', /mobbits.note/.test(after), after)
  check('the objective moved', /mobbits.far/.test(after), after)
  check('nothing names the old package', !/mobsquad/.test(after), after)
  await s.ask('kick Wrangler', 300); await quit(me)
  failed = summary()
} catch (e) {
  console.log('ERROR ' + e.stack)
} finally {
  await s.stop().catch(() => {})
}
process.exit(failed ? 1 : 0)
