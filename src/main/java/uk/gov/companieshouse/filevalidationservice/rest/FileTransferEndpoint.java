package uk.gov.companieshouse.filevalidationservice.rest;

import java.io.InputStream;
import org.springframework.stereotype.Component;
import uk.gov.companieshouse.api.error.ApiErrorResponseException;
import uk.gov.companieshouse.api.filetransfer.FileApi;
import uk.gov.companieshouse.api.filetransfer.FileDetailsApi;
import uk.gov.companieshouse.api.filetransfer.IdApi;
import uk.gov.companieshouse.api.handler.exception.URIValidationException;
import uk.gov.companieshouse.api.handler.filetransfer.InternalFileTransferClient;
import uk.gov.companieshouse.api.handler.filetransfer.PrivateFileTransferResourceHandler;
import uk.gov.companieshouse.api.model.ApiResponse;

@Component
public class FileTransferEndpoint {

    private final PrivateFileTransferResourceHandler fileTransferResourceHandler;

    public FileTransferEndpoint(final InternalFileTransferClient internalFileTransferClient) {
        this.fileTransferResourceHandler = internalFileTransferClient.privateFileTransferHandler();

    }

    public ApiResponse<IdApi> upload( final InputStream inputStream, final String contentType, String filename) throws ApiErrorResponseException, URIValidationException {
        return fileTransferResourceHandler
                .upload(inputStream,  contentType, filename)
                .execute();
    }

    public ApiResponse<FileDetailsApi> details( final String fileId ) throws ApiErrorResponseException, URIValidationException {
        return fileTransferResourceHandler
                .details( fileId )
                .execute();
    }

    public ApiResponse<FileApi> download( final String fileId ) throws ApiErrorResponseException, URIValidationException {
        return fileTransferResourceHandler
                .download( fileId )
                .execute();
    }

    public ApiResponse<Void> delete( final String fileId ) throws ApiErrorResponseException, URIValidationException {
        return fileTransferResourceHandler
                .delete( fileId )
                .execute();
    }
 }
