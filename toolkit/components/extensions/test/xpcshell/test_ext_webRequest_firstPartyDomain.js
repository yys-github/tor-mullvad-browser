"use strict";

const server = createHttpServer({ hosts: ["www.example.com", "example.org"] });
server.registerPathHandler("/page", (request, response) => {
  response.setHeader("Content-Type", "text/html");
  response.write('<script src="http://example.org/script.js"></script>');
});
server.registerPathHandler("/script.js", (request, response) => {
  response.setHeader("Content-Type", "text/javascript");
  response.write("");
});

add_task(async function test_firstPartyDomain() {
  const extension = ExtensionTestUtils.loadExtension({
    // Tor Browser is always in private browsing.
    incognitoOverride: "spanning",
    manifest: {
      browser_specific_settings: { gecko: { id: "fpd@tests.mozilla.org" } },
      permissions: ["webRequest", "<all_urls>"],
    },
    background() {
      browser.webRequest.onBeforeRequest.addListener(
        ({ url, type, firstPartyDomain }) => {
          browser.test.sendMessage("request", { url, type, firstPartyDomain });
        },
        { urls: ["<all_urls>"] }
      );
    },
  });
  await extension.startup();

  const page = await ExtensionTestUtils.loadContentPage(
    "http://www.example.com/page"
  );
  Assert.deepEqual(
    await extension.awaitMessage("request"),
    {
      url: "http://www.example.com/page",
      type: "main_frame",
      firstPartyDomain: "example.com",
    },
    "a top-level load has the site of its URL as first-party domain"
  );
  Assert.deepEqual(
    await extension.awaitMessage("request"),
    {
      url: "http://example.org/script.js",
      type: "script",
      firstPartyDomain: "example.com",
    },
    "a cross-site subresource has the first-party domain of its document"
  );

  await page.close();
  await extension.unload();
});
