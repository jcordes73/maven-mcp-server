package com.redhat.mcp.maven.repo;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import org.jsoup.Connection;
import org.jsoup.Connection.Response;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class MavenRepoHelper {

    private Logger log = Logger.getLogger(MavenRepoHelper.class);

    @ConfigProperty(name= "repo.host", defaultValue = "https://maven.repository.redhat.com/ga")
    private String repoHost;

    @ConfigProperty(name= "repo.username", defaultValue = "")
    private String username;

    @ConfigProperty(name= "repo.password", defaultValue = "")
    private String password;

    public boolean verifyArtifact(String groupId, String artifactId, String version) {
        boolean isValid = false;
        StringBuffer url = new StringBuffer()
            .append(repoHost)
            .append("/")
            .append(groupId.replace('.', '/'))
            .append("/")
            .append(artifactId);

        if (version != null) {
            url.append("/").append(version);
        }

        try {
            Document doc = getJsoupConnection(url.toString()).get();

            isValid = true;
        } catch (IOException e) {
            log.error(e.getMessage(), e);
            return false;
        }

        return isValid;    
    }

    public List<String> getArtifactVersions(String groupId, String artifactId) {
        ArrayList<String> versions = new ArrayList<String>();

        try {
            StringBuffer url = new StringBuffer()
            .append(repoHost)
            .append("/")
            .append(groupId.replace('.', '/'))
            .append("/")
            .append(artifactId);

            Document doc = getJsoupConnection(url.toString()).get();

            Element list = null;

            if (!doc.select("ul").isEmpty()) {
                list = doc.select("ul").getFirst();
            } else if (!doc.select("pre").isEmpty()) {
                list = doc.select("pre").getFirst();
            }

            for (Iterator<Element> it = list.children().iterator(); it.hasNext();){
                Element li = it.next();
                String href = li.select("a").getFirst().attr("href");

                if (!href.startsWith("@") && !href.equalsIgnoreCase("../") && href.endsWith("/")) {
                    versions.add(href.substring(0, href.length()-1).replace("./",""));
                }
            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

        Collections.sort(versions, new MavenVersionComparator());
        Collections.reverse(versions);

        return versions;
    }

    public String getArtifactPom(String groupId, String artifactId, String version) {
        String pom = null;

        try {
            StringBuffer url = new StringBuffer()
            .append(repoHost)
            .append("/")
            .append(groupId.replace('.', '/'))
            .append("/")
            .append(artifactId)
            .append("/")
            .append(version)
            .append("/")
            .append(artifactId)
            .append("-")
            .append(version)
            .append(".pom");

            Response response = getJsoupConnection(url.toString()).ignoreContentType(true).execute();

            pom  = new String(response.bodyAsBytes());

        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

        return pom;
    }

    private Connection getJsoupConnection(String url) {
        Connection jsoupConnection = null;

        if (username.isBlank()) {
            jsoupConnection = Jsoup.connect(url);
        } else {
            jsoupConnection = Jsoup.connect(url).auth(auth -> {
                return auth.credentials(username, password);
            });
        }

        boolean proxySet = false;
        String proxyHost = "";
        int proxyPort = 80;

        if (System.getenv("https_proxy") != null) {
            proxySet = true;
        
            URI proxy = null;

            try {
                proxy = new URI(System.getenv("https_proxy"));
            } catch (URISyntaxException e) {
            }

            if (proxy != null) {
                proxyHost = proxy.getHost();

                if (proxy.getPort() != -1) {
                    proxyPort = proxy.getPort();
                }
            }
        } 
        
        if (System.getProperty("http.proxyHost") != null) {
            proxySet = true;
            proxyHost = System.getProperty("http.proxyHost");
            if (System.getProperty("http.proxyPort") != null) {
                proxyPort = Integer.parseInt(System.getProperty("http.proxyPort"));
            }
        }

        if (proxySet) {
            jsoupConnection = jsoupConnection.proxy(proxyHost, proxyPort);
        }

        return jsoupConnection;
    }

}