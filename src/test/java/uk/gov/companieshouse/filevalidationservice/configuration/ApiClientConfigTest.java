package uk.gov.companieshouse.filevalidationservice.configuration;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith( MockitoExtension.class )
@Tag( "unit-test" )
class ApiClientConfigTest {

    @Test
    void internalFileTransferClientUsesConfiguredBasePath() {
        String basePath = "http://api.chs.local:4001";
        var client = new ApiClientConfig().internalFileTransferClient(basePath, "test-key");

        Assertions.assertEquals(basePath, client.getBasePath());
        Assertions.assertEquals(basePath, client.getInternalBasePath());
        Assertions.assertNotNull(client.privateFileTransferHandler());
    }

}
