package com.siot.IamportRestHttpClientJava;

import java.io.IOException;

import org.apache.http.HttpVersion;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.entity.StringEntity;
import org.apache.http.message.BasicHttpResponse;
import org.junit.Test;

import static org.junit.Assert.*;

public class IamportClientHttpTest {
	private static class TestResponse extends BasicHttpResponse implements CloseableHttpResponse {
		boolean closed;

		TestResponse(int status) throws IOException {
			super(HttpVersion.HTTP_1_1, status, "test");
			setEntity(new StringEntity("body", "UTF-8"));
		}

		public void close() {
			closed = true;
		}
	}

	@Test
	public void closesSuccessfulResponseAfterReadingBody() throws Exception {
		TestResponse response = new TestResponse(200);
		assertEquals("body", IamportClient.readResponse(response));
		assertTrue(response.closed);
	}

	@Test
	public void closesErrorResponseAndPreservesStatusException() throws Exception {
		TestResponse response = new TestResponse(404);
		try {
			IamportClient.readResponse(response);
			fail("Expected HTTP status error");
		} catch (RuntimeException expected) {
			assertEquals("Failed : HTTP error code : 404", expected.getMessage());
		}
		assertTrue(response.closed);
	}

	@Test
	public void encodesOneUtf8PathSegment() {
		assertEquals("AZaz09-._~", IamportClient.pathSegment("AZaz09-._~"));
		assertEquals("%2A%3B%3A%40", IamportClient.pathSegment("*;:@"));
		assertEquals("%F0%9F%98%80", IamportClient.pathSegment("\uD83D\uDE00"));
		assertEquals("null", IamportClient.pathSegment(null));
		assertEquals("a.%20%2F%3F%23%25%2B%EC%84%9C", IamportClient.pathSegment("a. /?#%+서"));
		assertEquals("%252F", IamportClient.pathSegment("%2F"));
	}

	@Test
	public void omitsEmptyOptionalStatus() {
		assertEquals("", IamportClient.optionalStatusSuffix(""));
		assertEquals("/paid", IamportClient.optionalStatusSuffix("paid"));
	}

	@Test(expected = IllegalArgumentException.class)
	public void rejectsEmptyRequiredSegment() {
		IamportClient.pathSegment("");
	}

	@Test
	public void rejectsDotSegments() {
		for (String value : new String[] {".", ".."}) {
			try {
				IamportClient.pathSegment(value);
				fail("Expected dot segment rejection");
			} catch (IllegalArgumentException expected) {
				assertTrue(expected.getMessage().contains("dot segment"));
			}
		}
	}
}
