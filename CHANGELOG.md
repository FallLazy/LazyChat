2.12.0

# ❄🌨 There's already snow, isn't it?

# Added:
* Global mute command (/global-mute). Send it first time — chat will be disabled for everyone, send it second time — chat will be enabled. Works for every chat btw
* tell/msg/w command replacer: now it can be used with MiniMessage
* Reply command for fast reply on last direct message 
* MiniTitle command: Literal Title command but with Minimessage instead of JSON. Created as NOT replace of command to not broke maps etc.
# Fixes:
* A little changed `<item>` ta
* I too stupid and forgot to check rights in `l-chat clear`. Now it's fixed
# Changes:
Now LazyChat was building for 1.21.8. That means about on newer version of API plugin may have some bugs, so report it in issues!  
ALSO, every command are rewritten to Brigadier (new, aka `modern`, method of work with commands... And I like it :D)  
* Config version now 8
* Plugin now REQUIRES Java 17 and newer for work
  * MC versions under 1.18 that runs on java older than 17 will not can run with LazyChat