package uk.gov.companieshouse.filevalidationservice.service;

import com.google.api.client.http.HttpHeaders;
import com.google.api.client.http.HttpResponseException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import uk.gov.companieshouse.api.error.ApiErrorResponseException;
import uk.gov.companieshouse.api.handler.exception.URIValidationException;
import uk.gov.companieshouse.api.model.ApiResponse;
import uk.gov.companieshouse.api.filetransfer.AvStatus;
import uk.gov.companieshouse.api.filetransfer.FileApi;
import uk.gov.companieshouse.api.filetransfer.FileDetailsApi;
import uk.gov.companieshouse.api.filetransfer.IdApi;
import uk.gov.companieshouse.filevalidationservice.exception.DownloadAvStatusException;
import uk.gov.companieshouse.filevalidationservice.exception.FileDownloadException;
import uk.gov.companieshouse.filevalidationservice.exception.FileUploadException;
import uk.gov.companieshouse.filevalidationservice.models.FileMetaData;
import uk.gov.companieshouse.filevalidationservice.models.FileValidation;
import uk.gov.companieshouse.filevalidationservice.repositories.FileValidationRepository;
import uk.gov.companieshouse.filevalidationservice.rest.FileTransferEndpoint;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

@ExtendWith( MockitoExtension.class )
class FileTransferServiceTest {

    private final static String TEST_FILE_ID = "test-file-id";
    private final static String TEST_FILE_NAME = "test-file-name";

    @Mock
    private FileTransferEndpoint fileTransferEndpoint;

    @Mock
    private FileValidationRepository fileValidationRepository;

    @InjectMocks
    private FileTransferService fileTransferService;

    @Test
    void testGetFile() throws ApiErrorResponseException, URIValidationException {
        // given
        var data = "Hello World!".getBytes();
        FileDetailsApi fileDetailsApi = new FileDetailsApi(TEST_FILE_ID, "avTimestamp", AvStatus.CLEAN, "contentType", 100L, TEST_FILE_NAME, "createdOn", null);
        FileApi fileApi = new FileApi(TEST_FILE_NAME, data, "mimeType", 100, "extension");
        ApiResponse<FileDetailsApi> detailsResponse = new ApiResponse<>(200, null, fileDetailsApi);
        ApiResponse<FileApi> downloadResponse = new ApiResponse<>(200, null, fileApi);

        // when
        when(fileTransferEndpoint.details(TEST_FILE_ID)).thenReturn(detailsResponse);
        when(fileTransferEndpoint.download(TEST_FILE_ID)).thenReturn(downloadResponse);
        Optional<FileApi> maybeFile = fileTransferService.get(TEST_FILE_ID);

        // then
        assertTrue(maybeFile.isPresent());
        assertThat(maybeFile.get().getFileName(), is(equalTo(TEST_FILE_NAME)));
        assertThat(maybeFile.get().getBody(), is(equalTo("Hello World!".getBytes())));

    }

    @Test
    void testGetFileInfectedThrowsException() throws ApiErrorResponseException, URIValidationException {
        // given
        FileDetailsApi fileDetailsApi = new FileDetailsApi(TEST_FILE_ID, "avTimestamp", AvStatus.INFECTED, "contentType", 100L, TEST_FILE_NAME, "createdOn", null);
        ApiResponse<FileDetailsApi> detailsResponse = new ApiResponse<>(200, null, fileDetailsApi);

        // when
        when(fileTransferEndpoint.details(TEST_FILE_ID)).thenReturn(detailsResponse);
        // then
        assertThrows(DownloadAvStatusException.class, () -> fileTransferService.get(TEST_FILE_ID));
        verify(fileTransferEndpoint, never()).download(any());
    }

    @Test
    void testGetFileNotScannedThrowsException() throws ApiErrorResponseException, URIValidationException {
        // given
        FileDetailsApi fileDetailsApi = new FileDetailsApi(TEST_FILE_ID, "avTimestamp", AvStatus.NOT_SCANNED, "contentType", 100L, TEST_FILE_NAME, "createdOn", null);
        ApiResponse<FileDetailsApi> detailsResponse = new ApiResponse<>(200, null, fileDetailsApi);

        // when
        when(fileTransferEndpoint.details(TEST_FILE_ID)).thenReturn(detailsResponse);
        // then
        assertThrows(FileDownloadException.class, () -> fileTransferService.get(TEST_FILE_ID));
        verify(fileTransferEndpoint, never()).download(any());
    }

    @Test
    void testGetFileNotFound() throws ApiErrorResponseException, URIValidationException {
        // given
        ApiResponse<FileDetailsApi> detailsResponse = new ApiResponse<>(404, null, null);

        // when
        when(fileTransferEndpoint.details(TEST_FILE_ID)).thenReturn(detailsResponse);
        Optional<FileApi> maybeFile = fileTransferService.get(TEST_FILE_ID);

        // then
        assertTrue(maybeFile.isEmpty());
    }

    @Test
    void testThrowsFileDownloadExceptionWhenApiErrorResponseStatus404() throws ApiErrorResponseException, URIValidationException {
        // given
        // when
        when(fileTransferEndpoint.details(TEST_FILE_ID)).thenThrow(new ApiErrorResponseException(new HttpResponseException.Builder(404, "Not Found", new HttpHeaders())));
        Optional<FileApi> maybeFile = fileTransferService.get(TEST_FILE_ID);

        // then
        assertTrue(maybeFile.isEmpty());
    }

    @Test
    void testThrowsFileDownloadExceptionWhenAPIErrorGettingDetails() throws ApiErrorResponseException, URIValidationException {
        // given
        // when
        when(fileTransferEndpoint.details(TEST_FILE_ID)).thenThrow(mock(ApiErrorResponseException.class));
        // then
        assertThrows(FileDownloadException.class, () -> fileTransferService.get(TEST_FILE_ID));
    }

    @Test
    void testThrowsFileDownloadExceptionWhenURIValidationExceptionGettingDetails() throws ApiErrorResponseException, URIValidationException {
        // given
        // when
        when(fileTransferEndpoint.details(TEST_FILE_ID)).thenThrow(mock(URIValidationException.class));
        // then
        assertThrows(FileDownloadException.class, () -> fileTransferService.get(TEST_FILE_ID));
    }

    @Test
    void testThrowsRuntimeExceptionWhenAPIErrorGettingFile() throws ApiErrorResponseException, URIValidationException {
        // given
        FileDetailsApi fileDetailsApi = new FileDetailsApi(TEST_FILE_ID, "avTimestamp", AvStatus.CLEAN, "contentType", 100L, TEST_FILE_NAME, "createdOn", null);
        ApiResponse<FileDetailsApi> detailsResponse = new ApiResponse<>(200, null, fileDetailsApi);

        // when
        when(fileTransferEndpoint.details(TEST_FILE_ID)).thenReturn(detailsResponse);
        when(fileTransferEndpoint.download(TEST_FILE_ID)).thenThrow(mock(ApiErrorResponseException.class));

        // then
        assertThrows(RuntimeException.class, () -> fileTransferService.get(TEST_FILE_ID));
    }

    @Test
    void testUploadFile() throws Exception {
        // Given
        byte[] bytes = "Hello world".getBytes(StandardCharsets.UTF_8);
        MultipartFile file = new MockMultipartFile("abc", null, "application/octet-stream", bytes);

        // when
        IdApi idApi = new IdApi("123");
        var fileValidationRecord = new FileValidation();
        fileValidationRecord.setId("084905471517321155");
        fileValidationRecord.setFileId("93c1a3f1-6c8f-4dbd-973d-d7c42b1bb525");
        when(fileTransferEndpoint.upload(any(), eq("text/csv"), eq("Test file")))
                .thenReturn(new ApiResponse<>(200, null, idApi));
        when(fileValidationRepository.insert((FileValidation) any())).thenReturn(fileValidationRecord);
        var response = fileTransferService.upload(file, new FileMetaData("Test file", "HMRC", "S3:HMRC" ));

        // then
        assertEquals("084905471517321155", response);
        ArgumentCaptor<InputStream> stream = ArgumentCaptor.forClass(InputStream.class);
        verify(fileTransferEndpoint).upload(stream.capture(), eq("text/csv"), eq("Test file"));
        assertArrayEquals(bytes, stream.getValue().readAllBytes());
        ArgumentCaptor<FileValidation> record = ArgumentCaptor.forClass(FileValidation.class);
        verify(fileValidationRepository).insert(record.capture());
        assertEquals("123", record.getValue().getFileId());
        assertEquals("Test file", record.getValue().getFileName());
        assertEquals("HMRC", record.getValue().getFromLocation());
        assertEquals("S3:HMRC", record.getValue().getToLocation());
    }

    @Test
    void testUploadFileThrowsApiErrorResponseException() throws ApiErrorResponseException, URIValidationException {
        // Given
        MultipartFile file = new MockMultipartFile("abc", null, "text/csv", "Hello world".getBytes() );

        // when
        when(fileTransferEndpoint.upload(any(), eq("text/csv"), any())).thenThrow(mock(ApiErrorResponseException.class));

        // then
        FileMetaData fileMetaData = new FileMetaData("Test file", "HMRC", "S3:HMRC");
        assertThrows(FileUploadException.class, () -> fileTransferService.upload(file, fileMetaData));
        verifyNoInteractions(fileValidationRepository);
    }

    @Test
    void testUploadFileThrowsIOExceptionException() throws IOException {
        // Given
        MultipartFile mockFile = mock(MultipartFile.class);
        when(mockFile.getInputStream()).thenThrow(new IOException("Unable to read file"));
        // then

        FileMetaData fileMetaData = new FileMetaData();
        assertThrows(FileUploadException.class, () -> fileTransferService.upload(mockFile, fileMetaData));
        verifyNoInteractions(fileTransferEndpoint, fileValidationRepository);
    }
}
