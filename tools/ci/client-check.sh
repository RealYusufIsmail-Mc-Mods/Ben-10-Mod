# purpose: start a dev client in a world, wear the Omnitrix, open the dial, transform; inputs: loader; output: out/ screenshots and log; example: client-check.sh forge
l=$1; mkdir -p out $l/run/saves; cp -R $l/build/gametest/world $l/run/saves/release-check; rm -f $l/run/saves/release-check/session.lock
python3 - $l/run/saves/release-check/level.dat <<'P'
import gzip,sys
p=sys.argv[1]; b=gzip.open(p).read(); k=b'\x01\x00\x0dallowCommands'
assert k in b; i=b.index(k)+len(k); gzip.open(p,'wb').write(b[:i]+b'\x01'+b[i+1:])
P
printf 'pauseOnLostFocus:false\ntutorialStep:none\nonboardAccessibility:false\nrenderDistance:4\nguiScale:2\nmaxFps:30\n' > $l/run/options.txt
export LIBGL_ALWAYS_SOFTWARE=1; openbox & 
L=out/$l.log; ./gradlew -I tools/ci/client-quick.gradle :$l:runClient > $L 2>&1 & G=$!
r=timeout
for i in $(seq 1 200); do sleep 3; grep -q 'joined the game' $L && { r=joined; break; }; kill -0 $G 2>/dev/null || { r=exited; break; }
  [ $i -ge 15 ] && [ $((i%5)) = 0 ] && { xdotool mousemove 480 352 click 1; sleep 1; xdotool mousemove 800 272 click 1; } # vanilla's Experimental Settings prompt
  [ $((i%20)) = 0 ] && import -window root out/wait-$i.png; done
echo "$l: $r after $((i*3))s"; [ $r = joined ] || { import -window root out/fail.png; tail -40 $L; exit 1; }
shot() { import -window root out/$1.png; }
say() { xdotool key slash; sleep 1.5; xdotool type --delay 40 "$1"; sleep .5; xdotool key Return; sleep 2; }
sleep 25; xdotool search --name Minecraft windowfocus; shot 1-joined
say 'time set day'; say 'gamemode creative'; say 'kill @e[type=!player]'; say 'clear @s'; say 'give @s bentenmod:omnitrix_watch'; shot 2-given
xdotool click 3; sleep 4; shot 3-worn
xdotool key g; sleep 3; shot 4-dial
xdotool key Return; sleep 2; shot 5-cutin; sleep 8; xdotool key F5; sleep 2; shot 6-alien
xdotool key v; sleep 2; shot 7-power; sleep 5
xdotool key e; sleep 3; shot 8-inventory; xdotool key Escape; sleep 1
say 'summon bentenmod:vilgax ~ ~ ~6'; sleep 3; shot 9-mob
sleep 10; ok=0; kill -0 $G 2>/dev/null || { echo "client died"; ok=1; }
ls $l/run/crash-reports 2>/dev/null && { cp -R $l/run/crash-reports out/; ok=1; }
echo "log lines naming the mod with an error:"; grep -iE 'ERROR|FATAL|Exception|Unable to load|missing' $L | grep -iE 'benten|gecko|mixin' | sort -u | head -20
exit $ok
