package vn.rikkei.jobmatch.ai;

class InvalidLlmOutputException extends RuntimeException {
    InvalidLlmOutputException(String message) {
        super(message);
    }

    InvalidLlmOutputException(String message, Throwable cause) {
        super(message, cause);
    }
}
