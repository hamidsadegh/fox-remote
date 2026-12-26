package local.fox.qremote;

/** Translate the common touch surface into a provider's remote key names. */
final class Commands {
    static String android(String key){
        switch(key){
            case "RETURN":return "BACK";
            case "ENTER":return "DPAD_CENTER";
            case "UP":case "DOWN":case "LEFT":case "RIGHT":return "DPAD_"+key;
            case "VOLUP":return "VOLUME_UP";
            case "VOLDOWN":return "VOLUME_DOWN";
            case "MUTE":return "VOLUME_MUTE";
            case "PLAY":case "PAUSE":return "MEDIA_"+key;
            default:return key;
        }
    }
    static String sony(String key){
        switch(key){
            case "VOLUP":return "volumeup";
            case "VOLDOWN":return "volumedown";
            case "ENTER":return "confirm";
            default:return key.toLowerCase(java.util.Locale.ROOT);
        }
    }
    static String lg(String key){
        switch(key){
            case "RETURN":return "BACK";
            case "VOLUP":return "VOLUMEUP";
            case "VOLDOWN":return "VOLUMEDOWN";
            default:return key;
        }
    }
}
