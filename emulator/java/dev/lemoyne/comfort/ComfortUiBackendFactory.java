package dev.lemoyne.comfort;

import android.content.Context;

/** Emulator source set only. No production service, HMG-API client or authentication. */
final class ComfortUiBackendFactory {
    static boolean forceDark(){return true;}
    static ComfortUiBackend open(Context context){return EmulatorBackend.get(context);}
}
