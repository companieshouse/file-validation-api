package uk.gov.companieshouse.filevalidationservice.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.google.api.client.http.HttpHeaders;
import com.google.api.client.http.HttpResponseException.Builder;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.companieshouse.api.error.ApiErrorResponseException;
import uk.gov.companieshouse.api.filetransfer.FileApi;
import uk.gov.companieshouse.api.filetransfer.FileDetailsApi;
import uk.gov.companieshouse.api.filetransfer.IdApi;
import uk.gov.companieshouse.api.handler.filetransfer.InternalFileTransferClient;
import uk.gov.companieshouse.api.handler.filetransfer.PrivateFileTransferResourceHandler;
import uk.gov.companieshouse.api.handler.filetransfer.request.PrivateFileTransferDelete;
import uk.gov.companieshouse.api.handler.filetransfer.request.PrivateFileTransferDownload;
import uk.gov.companieshouse.api.handler.filetransfer.request.PrivateFileTransferGetDetails;
import uk.gov.companieshouse.api.handler.filetransfer.request.PrivateFileTransferUpload;
import uk.gov.companieshouse.api.model.ApiResponse;

@ExtendWith(MockitoExtension.class)
@Tag("unit-test")
class FileTransferEndpointTest {

    @Mock
    private InternalFileTransferClient internalFileTransferClient;
    @Mock
    private PrivateFileTransferResourceHandler handler;
    @Mock
    private PrivateFileTransferUpload upload;
    @Mock
    private PrivateFileTransferGetDetails details;
    @Mock
    private PrivateFileTransferDownload download;
    @Mock
    private PrivateFileTransferDelete delete;

    private FileTransferEndpoint fileTransferEndpoint;

    @BeforeEach
    void setUp() {
        when(internalFileTransferClient.privateFileTransferHandler()).thenReturn(handler);
        fileTransferEndpoint = new FileTransferEndpoint(internalFileTransferClient);
    }

    @Test
    void uploadReturnsUnsupportedMediaTypeWhenFileIsInvalid() throws Exception {
        InputStream stream = new ByteArrayInputStream(new byte[0]);
        when(handler.upload(stream, "text/csv", "file.csv")).thenReturn(upload);
        when(upload.execute()).thenThrow(apiError(415));

        ApiErrorResponseException error = assertThrows(ApiErrorResponseException.class,
                () -> fileTransferEndpoint.upload(stream, "text/csv", "file.csv"));
        assertEquals(415, error.getStatusCode());
    }

    @Test
    void uploadReturnsOkWhenUploadSucceeds() throws Exception {
        InputStream stream = new ByteArrayInputStream("contents".getBytes(StandardCharsets.UTF_8));
        when(handler.upload(stream, "text/csv", "file.csv")).thenReturn(upload);
        when(upload.execute()).thenReturn(new ApiResponse<>(200, Map.of(), new IdApi("1")));

        var response = fileTransferEndpoint.upload(stream, "text/csv", "file.csv");

        assertEquals(200, response.getStatusCode());
        assertEquals("1", response.getData().getId());
        verify(handler).upload(stream, "text/csv", "file.csv");
    }

    @Test
    void detailsReturnsNotFoundWhenFileDoesNotExist() throws Exception {
        when(handler.details("1")).thenReturn(details);
        when(details.execute()).thenThrow(apiError(404));

        ApiErrorResponseException error = assertThrows(ApiErrorResponseException.class,
                () -> fileTransferEndpoint.details("1"));
        assertEquals(404, error.getStatusCode());
    }

    @Test
    void detailsReturnsFileDetailsWhenFileExists() throws Exception {
        FileDetailsApi fileDetails = new FileDetailsApi().id("1");
        when(handler.details("1")).thenReturn(details);
        when(details.execute()).thenReturn(new ApiResponse<>(200, Map.of(), fileDetails));

        var response = fileTransferEndpoint.details("1");

        assertEquals(200, response.getStatusCode());
        assertSame(fileDetails, response.getData());
    }

    @Test
    void downloadReturnsNotFoundWhenFileDoesNotExist() throws Exception {
        when(handler.download("1")).thenReturn(download);
        when(download.execute()).thenThrow(apiError(404));

        ApiErrorResponseException error = assertThrows(ApiErrorResponseException.class,
                () -> fileTransferEndpoint.download("1"));
        assertEquals(404, error.getStatusCode());
    }

    @Test
    void downloadReturnsFileWhenFileExists() throws Exception {
        FileApi file = new FileApi().fileName("file.csv").body(new byte[]{1, 2});
        when(handler.download("1")).thenReturn(download);
        when(download.execute()).thenReturn(new ApiResponse<>(200, Map.of(), file));

        var response = fileTransferEndpoint.download("1");

        assertEquals(200, response.getStatusCode());
        assertSame(file, response.getData());
    }

    @Test
    void deleteReturnsInternalServerErrorWhenDeletionFails() throws Exception {
        when(handler.delete("1")).thenReturn(delete);
        when(delete.execute()).thenThrow(apiError(500));

        ApiErrorResponseException error = assertThrows(ApiErrorResponseException.class,
                () -> fileTransferEndpoint.delete("1"));
        assertEquals(500, error.getStatusCode());
    }

    @Test
    void deleteReturnsNoContentWhenDeletionSucceeds() throws Exception {
        when(handler.delete("1")).thenReturn(delete);
        when(delete.execute()).thenReturn(new ApiResponse<>(204, Map.of()));

        var response = fileTransferEndpoint.delete("1");

        assertEquals(204, response.getStatusCode());
    }

    private static ApiErrorResponseException apiError(int status) {
        return new ApiErrorResponseException(new Builder(status, "API error", new HttpHeaders()));
    }
}
