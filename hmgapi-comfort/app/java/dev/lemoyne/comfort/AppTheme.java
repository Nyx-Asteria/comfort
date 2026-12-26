package dev.lemoyne.comfort;

/** Portable API-19-friendly palette tokens. No Android or Comfort policy dependencies. */
public final class AppTheme {
    public static final String KIA = "kia", HYUNDAI_LIGHT = "hyundai_light", HYUNDAI_DARK = "hyundai_dark", GENESIS = "genesis";
    public static String normalize(String id) {
        return HYUNDAI_LIGHT.equals(id) || HYUNDAI_DARK.equals(id) || GENESIS.equals(id) ? id : KIA;
    }
    public static final class Palette {
        public final String id;
        public final boolean night;
        public final int text, secondary, line, panel, selected, accent, heat, cool, backgroundStart, backgroundEnd, neutral, switchThumb;
        private Palette(String id, boolean night, int text, int secondary, int line, int panel, int selected,
                        int accent, int heat, int cool, int start, int end, int neutral, int thumb) {
            this.id=id; this.night=night; this.text=text; this.secondary=secondary; this.line=line; this.panel=panel;
            this.selected=selected; this.accent=accent; this.heat=heat; this.cool=cool;
            this.backgroundStart=start; this.backgroundEnd=end; this.neutral=neutral; this.switchThumb=thumb;
        }
    }
    public static Palette resolve(String value, boolean systemNight) {
        String id=normalize(value);
        if(HYUNDAI_LIGHT.equals(id))
            return new Palette(id,false,0xff202830,0xff4b5b68,0xffb9c8d2,0xffedf3f7,0xffd5e8f4,
                    0xff006da3,0xffa54b15,0xff126c97,0xfff6fafc,0xffe2edf3,0xffc3ced6,0xffffffff);
        if(HYUNDAI_DARK.equals(id))
            return new Palette(id,true,0xfff0f5f7,0xffb2c0ca,0xff34434e,0xff101b23,0xff143747,
                    0xff35bce9,0xfff0a063,0xff81c7e4,0xff070b0e,0xff10232e,0xff3c505d,0xfff0f9fd);
        if(GENESIS.equals(id))
            return new Palette(id,true,0xffeeeae6,0xffbdb7b1,0xff393431,0xff201e1d,0xff392b25,
                    0xffd09a78,0xfff0a063,0xff81c7e4,0xff101010,0xff1c1918,0xff49433f,0xfff5e9df);
        return systemNight
            ? new Palette(KIA,true,0xffeeeef2,0xffb5b3c1,0xff42414d,0xff1c1c25,0xff383247,
                    0xffad9acb,0xfff0a063,0xff81c7e4,0xff15171e,0xff262331,0xff454552,0xfff1edf7)
            : new Palette(KIA,false,0xff292833,0xff5c5968,0xffc9c6d1,0xffeeedf3,0xffd8d1e8,
                    0xff655181,0xffa54b15,0xff126c97,0xfff6f5f8,0xffe5e2eb,0xffc9c5d2,0xffffffff);
    }
    private AppTheme(){}
}
