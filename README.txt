STRENGTHCLIPPER (Minecraft 1.21.11, Fabric)

BUILD ON GITHUB (no setup on your PC):
1. Upload everything in this folder to the ROOT of your repo (keep .github and src folders).
2. Open the Actions tab -> latest "build" run -> download "StrengthClipper-jar" under Artifacts.
3. Unzip it and put the .jar into .minecraft/mods (needs Fabric Loader + Fabric API installed).

USE:
- Install ffmpeg (https://www.gyan.dev/ffmpeg/builds/): add to PATH or put ffmpeg.exe in .minecraft/StrengthClipper/
- Audio devices: run  ffmpeg -list_devices true -f dshow -i dummy
  then edit .minecraft/StrengthClipper/config.properties:
    mic=Microphone (your device name)
    loopback=virtual-audio-capturer   (game sound + Simple Voice Chat)
- Keys: F8 start/stop, Numpad 1/2/3 = clip last 15/30/60 seconds
- Folders: StrengthClipper/Videos (long recordings), StrengthClipper/Medal Clipper (clips)
- Click the "S" button on the title / pause screen.
