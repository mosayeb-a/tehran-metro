package com.ma.tehro.feature.map.city

import com.binayshaw7777.leaflekt.LeaflektController

/**
 * Loads the mapbox-gl-rtl-text plugin (bundled in assets/leaflet/) into MapLibre so Persian/Arabic
 * labels are shaped and ordered correctly. Safe to call many times: MapLibre throws if the plugin is
 * registered twice, so we check the status first (the WebView is pooled/reused by Leaflekt).
 *
 * `false` as the 2nd argument = load eagerly at start (not lazily on the first RTL label).
 */
internal object LeaflektRtl {
    private const val PLUGIN_URL =
        "https://appassets.androidplatform.net/assets/leaflet/mapbox-gl-rtl-text.js"

    private val SCRIPT = """
        (function () {
            try {
                if (typeof maplibregl === 'undefined') return;
                var status = maplibregl.getRTLTextPluginStatus ? maplibregl.getRTLTextPluginStatus() : 'unavailable';
                if (status !== 'unavailable') return;
                var p = maplibregl.setRTLTextPlugin('$PLUGIN_URL', false);
                if (p && p.catch) p.catch(function (e) { console.log('rtl plugin failed: ' + e); });
            } catch (e) { console.log('rtl plugin error: ' + e); }
        })();
    """.trimIndent()

    fun enable(controller: LeaflektController) = controller.executeJavaScript(SCRIPT)
}
