package com.myboat.signalk.adapter.web;

import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * signalk-adapter-web has no @SpringBootApplication of its own (that lives in
 * signalk-bootstrap); @WebMvcTest needs one nearby to bootstrap its slice context.
 */
@SpringBootApplication
class TestWebApplication {
}
