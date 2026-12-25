package app.tfibanisa;

import java.util.Set;

final class Failover {
    static String next(String[] urls, Set<String> failed) {
        if (urls != null) for (String url : urls) {
            if (url != null && url.startsWith("https://") && !failed.contains(url)) return url;
        }
        return null;
    }
}
