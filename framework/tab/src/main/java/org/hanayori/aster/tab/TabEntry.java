package org.hanayori.aster.tab;

/**
 * A fake player-list entry, shown only to the viewer it was returned for.
 *
 * @param text          MiniMessage text; {@code <key>} and PlaceholderAPI placeholders resolve against the viewer
 * @param order         higher values sort first, like {@link TabAdapter#listOrder}
 * @param latency       ping in milliseconds, which sets the signal bars
 * @param skinValue     base64 texture value for the head icon, or {@code null} for a default skin
 * @param skinSignature the texture's signature, or {@code null}
 */
public record TabEntry(String text, int order, int latency, String skinValue, String skinSignature) {

    /**
     * An empty slot with a blank head (skin from mineskin.org/skins/c3ab28293b3342f1bea7584c481951f0).
     * Grid slots left {@code null} use this.
     */
    public static final TabEntry BLANK = new TabEntry("", 0, 0,
        "ewogICJ0aW1lc3RhbXAiIDogMTc4NzE1OTAwMzg0OSwKICAicHJvZmlsZUlkIiA6ICIzN2VhNTQ5MTE3MTU0NDgzYmY0N2VmNGM3MzMwMWIzYiIsCiAgInByb2ZpbGVOYW1lIiA6ICJSeXV6bG4iLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTVkMmI5NGViNjNhZjMwMTdiNjllZGRmYTIwZmRkYjBhMGJkNzM0YTVlZTFhNmU1ZjQ2ZDdlY2RkMWI4MmM1MiIKICAgIH0KICB9Cn0=",
        "Jb8N5ZMs5WE/1wK7/2gjS8fOVfyHZeLaiN9qIDW3IkSWA79gh5zp9LM6znJd1CN1bgB+Q6LmJROCFVdUO9meB08/0a34tBi5zKuzX+9v05fFc0A2GubtMFurMcdOw+dp/FQAEk/adk1fVWlgJ8W0+WzC8IML+L9t8sxcEGbpNlcxvYBpw5XoFT8VfzU1XYIkWm6EQyzWhT+CP4S6/jy6+i/yjfvMstJQSq9IbRr1rFql/VCA7hPLTfRsDRw0uPR2hXGlwzVxEFJQSnRuHZyIVJ6x9mdAaUxyxSygH4EMaRuClMwUfYVlUEAxZbrg58idX7oo2x9fmLjIznceOWigyaTi9nIEcUVkFmPEOcTUFDS1oxpOKZ0MSU5GvsbDbeLW1sL+K9SBsF1yLBW9X//bRggyBMUA8M77JDRgnFoJ9glr8kHNQkbDmrcXm01Hfp0mg6ZUsyHjhwaCj/QIzxCJLfcu0He/Vtl1ysCzu1CrhK+kjdSijHM4GfSA0BiPnEoS+CdfV77TBBMN7AMYeUjwSX4JgnalCfgknp+QadaAQaYiudA7VYrl02/7iY6UeZO9RdpzKIRFUo/9qO7ySouprrlQ+KRTuMLBztB6P9Wxr3z1iCiDuFOl7xqzkFbpgwnDLPZb9uZ0WQvNoUpPZIVyoXv6Zqm8g/Ay2qh/t7/EuH8=");

    public static TabEntry of(String text) {
        return new TabEntry(text, 0, 0, null, null);
    }

    public static TabEntry of(String text, int order) {
        return new TabEntry(text, order, 0, null, null);
    }

    public TabEntry withText(String text) {
        return new TabEntry(text, this.order, this.latency, this.skinValue, this.skinSignature);
    }
}
