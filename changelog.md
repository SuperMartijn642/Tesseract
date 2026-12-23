### Tesseract 1.0.41
- Added config option to show a static texture inside tesseracts instead of the end portal effect
- Fixed crash when loading a world with a corrupted tesseract save file
- Fixed tesseracts placed by commands or structure blocks ignoring their transfer and redstone settings
- Fixed tesseracts not detecting redstone power when placed next to an active redstone source
- Fixed Jade showing its own energy, fluid, and item info for tesseracts
- Fixed tesseracts getting disconnected when clicking the grayed-out 'Set' button
- Fixed category text overlapping the channel list in the tesseract screen
- Fixed channel list sometimes appearing empty after other players remove channels
- Fixed channels getting lost when the game crashes while saving
- Fixed tesseracts permanently losing their channel when its save file can't be read
- Fixed inside of tesseracts not rendering when using shader packs
- Fixed channel names in the tesseract screen being cut off too early
- Fixed tesseracts at chunk borders keeping neighboring chunks loaded
- Fixed tesseract option in Jade's plugin settings not being translated
- Fixed some text in the tesseract screen not being translatable
- Fixed typo in the Russian translations

### Tesseract 1.0.40
- Operators can now remove channels of other players by holding shift
- Improved loading of channel creator names and heads in the tesseract screen
- Fixed modified clients being able to connect tesseracts to other players' private channels
- Fixed modified clients being able to change tesseracts from anywhere
- Fixed players getting disconnected when joining a server with more than 500 channels
- Fixed some mods ignoring the send and receive settings of tesseracts when extracting from them
- Fixed tesseracts placed next to each other sometimes transferring resources between their channels
- Fixed crash when another mod accesses a tesseract's storage client-side
- Fixed tesseracts losing their settings when placed right after a tesseract was removed at the same position
- Fixed tesseracts sometimes losing their channels when loading partially saved data
- Fixed worlds staying in memory after leaving them
- Fixed stored energy and energy capacity becoming negative with very large energy storages
- Fixed the channel list not scrolling with touchpads and smooth scrolling mice
- Fixed the hover highlight of channels in the tesseract screen only covering part of the channel

### Tesseract 1.0.39a
- Fixed crash due to unobfuscated jar being published

### Tesseract 1.0.39
- Improved performance when inserting into/extracting from tesseracts on large channels 
- Improved performance when querying capabilities for neighboring blocks
- Improved performance when adding/removing channels when there are a lot of online players
- Tesseract block entities are now cached rather than queried from the world
- Client will now only be sent channels that are public or created by its player 
- Reduced packet sizes for tesseract and channel data
- Added checks to prevent malicious actors from sending packets the wrong direction
- Added checks to prevent excessive memory allocation from malicious packets
- Fixed tesseracts inserting into the wrong side of neighboring blocks
- Fixed 2 buttons on the left of the tesseract interface not highlighting correctly when hovered

### Tesseract 1.0.38
- Improved memory allocation for tesseract handling
- Fixed crash when narrating lock button in channel creation screen
- Fixed crash when a neighboring block proxies the tesseract's storage back to the tesseract

### Tesseract 1.0.37
- Added support for WTHIT
- Added Turkish translations (thanks to RuyaSavascisi!)

### Tesseract 1.0.36
- Fixed data for last placed tesseract sometimes getting overwritten when placing a new tesseract after loading a save
- Added Simplified Chinese translations (thanks to YCJ-GuLi!)
- Updated Russian translations (thanks to Vladislove99!)

### Tesseract 1.0.35a
- Fixed crash with Tom's Simple Storage

### Tesseract 1.0.35
- Fixed player skins inside the tesseract screen not rendering sometimes

### Tesseract 1.0.34
- Added Ukrainian translations (thanks to SKZGx!)
- Fixed tesseracts getting stuck not transferring
- Fixed error message when loading a world without previous tesseract data

### Tesseract 1.0.33
- Fixed rare crash when invalid tesseract references are removed

### Tesseract 1.0.32a
- Fixed missing atlas entries for the tesseract's textures

### Tesseract 1.0.32
- Fixed rare stack overflow error

### Tesseract 1.0.31
- Fixed tesseract save data loading

### Tesseract 1.0.30
- Initial release of Tesseract for Fabric
