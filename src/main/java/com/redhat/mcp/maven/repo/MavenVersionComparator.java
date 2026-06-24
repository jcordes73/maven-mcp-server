package com.redhat.mcp.maven.repo;

import java.util.Comparator;

import org.apache.maven.artifact.versioning.ComparableVersion;

public class MavenVersionComparator implements Comparator<String> {

    @Override
    public int compare(String version1, String version2) {
        ComparableVersion comparableVersion1 = new ComparableVersion(version1);
        ComparableVersion comparableVersion2 = new ComparableVersion(version2);

        return comparableVersion1.compareTo(comparableVersion2);
    }

}
