package wtf.vexance.ui.clickgui;

public final class ClickGuiRegion {
    public final RegionType type;
    public final Object owner;
    public final Object data;
    public float x;
    public float y;
    public float width;
    public float height;
    public float alpha;
    public boolean clipped;

    public ClickGuiRegion(RegionType type, Object owner, Object data) {
        this.type = type;
        this.owner = owner;
        this.data = data;
    }

    public enum RegionType {
        dim,
        panel,
        section,
        sectitle,
        railnav,
        raillabel,
        topbtn,
        search,
        preview,
        card,
        gear,
        bindchip,
        setrow,
        checkrow,
        relayrow,
        modechip,
        esptarget,
        empty,
        themchip,
        themerandom,
        themename,
        themesave,
        themdelete,
        styleseg,
        setshelf,
        fontcard,
        setback,
        hudcard,
        hudpreview,
        blurcard,
        bslider,
        cfgchip,
        importbox,
        activate,
        namebox,
        cfgrow,
        status,
        sharebg,
        sharebox,
        shareact,
        pickerbg,
        pickerbox,
        pickerclose,
        pickersv,
        pickerhue,
        pickerpreset,
        pickerhex,
        pickercopy,
        blockbg,
        blockbox,
        blockclose,
        blocksearch,
        blockclear,
        blockrow,
        blockdone,
        cosmsearch,
        cosmchip,
        cosmrow,
        trksearch,
        trkchip,
        trkctrl,
        trkrow,
        trklabel,
        trkhint,
        scrollbar
    }
}
