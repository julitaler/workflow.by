package org.example.gateway.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FileNameParserTest {

    @Test
    void parsesMtsFileName() {
        DocumentPackage pkg = FileNameParser.parse("MTS_207321470798_202603_9280503800.pdf");
        assertEquals("207321470798", pkg.getAccount());
        assertEquals("202603", pkg.getPeriod());
        assertEquals(PackageStatus.FETCHED, pkg.getStatus());
    }

    @Test
    void handlesNonMatchingNameGracefully() {
        DocumentPackage pkg = FileNameParser.parse("random-document.pdf");
        assertNull(pkg.getAccount());
        assertNull(pkg.getPeriod());
        assertEquals("random-document.pdf", pkg.getFileName());
    }
}
