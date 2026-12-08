package com.afrifootball.datafoundation.dataseed;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/** Reads the dev seed CSV files and computes a checksum over all of them combined. */
class CsvSeedReader {

    private final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

    List<Resource> listSeedFiles(String location) throws IOException {
        Resource[] resources = resolver.getResources(location + "/*.csv");
        List<Resource> sorted = new ArrayList<>(Arrays.asList(resources));
        sorted.sort(Comparator.comparing(Resource::getFilename));
        return sorted;
    }

    List<CSVRecord> read(Resource resource) throws IOException {
        try (Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            return CSVFormat.DEFAULT.builder()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .build()
                    .parse(reader)
                    .getRecords();
        }
    }

    /** SHA-256 over the concatenated bytes of every seed file, in filename order. */
    String checksum(List<Resource> resources) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (Resource resource : resources) {
                try (var in = resource.getInputStream()) {
                    digest.update(in.readAllBytes());
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new IllegalStateException("Unable to checksum dev seed files", e);
        }
    }
}
