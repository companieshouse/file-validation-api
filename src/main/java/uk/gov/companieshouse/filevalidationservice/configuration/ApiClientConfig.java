package uk.gov.companieshouse.filevalidationservice.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import uk.gov.companieshouse.api.handler.filetransfer.FileTransferHttpClient;
import uk.gov.companieshouse.api.handler.filetransfer.InternalFileTransferClient;

@Configuration
public class ApiClientConfig {

    @Bean
    public InternalFileTransferClient internalFileTransferClient(
            @Value( "${file.transfer.api.url}") String internalFileTransferApiBasePath,
            @Value("${chs.internal.api.key}") String internalApiKey
    ) {
        FileTransferHttpClient fileTransferHttpClient = new FileTransferHttpClient(internalApiKey);
        InternalFileTransferClient internalFileTransferClient = new InternalFileTransferClient(fileTransferHttpClient);

        internalFileTransferClient.setBasePath(internalFileTransferApiBasePath);
        internalFileTransferClient.setInternalBasePath(internalFileTransferApiBasePath);

        return internalFileTransferClient;
    }


}
