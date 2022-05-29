package net.sourceforge.processdash.tool.bridge.impl;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.ProxySelector;
import java.net.URL;
import java.util.Collections;
import java.util.Date;
import java.util.Map;

import org.slf4j.helpers.MessageFormatter;

import com.github.markusbernhardt.proxy.ProxySearch;
import com.github.markusbernhardt.proxy.util.Logger;
import com.github.markusbernhardt.proxy.util.Logger.LogBackEnd;
import com.github.markusbernhardt.proxy.util.Logger.LogLevel;

public class NetworkInitializer implements Runnable {

    private Map config;

    public NetworkInitializer(Map config) {
        this.config = config;
    }

    public void run() {
        setupProxy();
    }

    private void setupProxy() {
        long start = System.currentTimeMillis();

        boolean debug = "true".equals(config.get("debug.proxy"));
        if (debug)
            Logger.setBackend(new ProxyLogger());

        // Use the static factory method getDefaultProxySearch to create a proxy
        // search instance configured with the default proxy search strategies
        // for the current environment.
        ProxySearch proxySearch = ProxySearch.getDefaultProxySearch();

        // Invoke the proxy search. This will create a ProxySelector with the
        // detected proxy settings.
        ProxySelector proxySelector = proxySearch.getProxySelector();

        // Install this ProxySelector as default ProxySelector for all
        // connections.
        ProxySelector.setDefault(proxySelector);

        // generate log message with the setup results
        long elapsed = System.currentTimeMillis() - start;
        Logger.log(getClass(), LogLevel.INFO,
            "Proxy setup took {} ms, installed proxy selector: {}", elapsed,
            proxySelector);
    }



    private static class ProxyLogger implements LogBackEnd {

        public void log(Class<?> clazz, LogLevel loglevel, String msg,
                Object... params) {
            System.out.println(new Date() + " " + clazz);
            System.out.println(loglevel + ": "
                    + MessageFormatter.arrayFormat(msg, params).getMessage());
        }

    }



    public static void main(String[] args) {
        try {
            if (System.getProperty("noinit") == null)
                new NetworkInitializer(Collections.EMPTY_MAP).run();

            curl(args[0]);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void curl(String url) throws Exception {
        URL u = new URL(url);
        HttpURLConnection conn = (HttpURLConnection) u.openConnection();
        conn.connect();
        int status = conn.getResponseCode();
        System.out.println("Status: " + status);
        InputStream in = new BufferedInputStream(conn.getInputStream());
        OutputStream out = new BufferedOutputStream(System.out);
        int c;
        while ((c = in.read()) != -1)
            out.write(c);
        out.flush();
        in.close();
    }

}
