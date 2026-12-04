#!/bin/sh
# Moves players' BetonQuest progress (tags, points, journal entries, objectives) from the quest package `mobsquad` to
# `mobbits`, for the upgrade from MobSquad 0.13.x to Mobbits 0.14.0. For BetonQuest's own SQLite database only.
#
#   scripts/move-quest-progress.sh <server folder>
#
# Run it with the server stopped. It copies plugins/BetonQuest/database.db to database.db.before-mobbits first and
# refuses to run if that copy already exists, so a second run can't overwrite the backup. It changes only values that
# start with `mobsquad>` or `mobsquad.`, the package's own prefix. To undo, stop the server and copy the backup back.
set -eu
server=${1:?usage: move-quest-progress.sh <server folder>}
db="$server/plugins/BetonQuest/database.db"
backup="$db.before-mobbits"
command -v sqlite3 >/dev/null || { echo "This needs the sqlite3 command." >&2; exit 2; }
[ -f "$db" ] || { echo "No BetonQuest database at $db. A server using MySQL needs the same change made there by hand." >&2; exit 2; }
[ ! -e "$backup" ] || { echo "$backup is already there, so this has run before. Nothing changed." >&2; exit 3; }

# Paper holds the world's session.lock while the server runs
level=$(sed -n 's/^level-name=//p' "$server/server.properties" 2>/dev/null | tr -d '\r')
lock="$server/${level:-world}/session.lock"
if [ -f "$lock" ] && command -v lsof >/dev/null && lsof "$lock" >/dev/null 2>&1; then
  echo "The server looks like it's running ($lock is open). Stop it first. Nothing changed." >&2; exit 4
fi

cp -p "$db" "$backup"
echo "Backed up the database to $backup"

sql=""
for table in $(sqlite3 "$db" "select name from sqlite_master where type = 'table' and name not like 'sqlite_%'"); do
  for column in $(sqlite3 "$db" "select name from pragma_table_info('$table')"); do
    n=$(sqlite3 "$db" "select count(*) from \"$table\" where \"$column\" like 'mobsquad>%' or \"$column\" like 'mobsquad.%'")
    if [ "$n" != 0 ]; then
      echo "  $table.$column: $n"
      sql="$sql UPDATE \"$table\" SET \"$column\" = 'mobbits' || substr(\"$column\", 9) WHERE \"$column\" LIKE 'mobsquad>%' OR \"$column\" LIKE 'mobsquad.%';"
    fi
  done
done
if [ -z "$sql" ]; then echo "No progress was stored under mobsquad, so nothing needed moving."; exit 0; fi
sqlite3 "$db" "BEGIN; $sql COMMIT;"
echo "Moved. Start the server with the quest package in QuestPackages/mobbits."
