# A Classroom Avatar Pipeline for Tenant Onboarding

The decision is to keep avatar preparation in the onboarding service: upload the learner's image, crop it to a square, compress it for profile pages, then write the resulting image reference onto the user record. Infrai fits this boundary because one key and one API cover both image processing and the account write, so the course platform does not need a second vendor client.

This is an architecture decision record expressed as working Java. It follows the path a teacherly product team can review in one sitting: the runnable code comes first, then the choice and its consequences.

## Run the example

Set `INFRAI_API_KEY`, then provide a tenant, user, email, and local image file:

```sh
export INFRAI_API_KEY="your-key"
javac -d out $(find src -name '*.java')
java -cp out example.AvatarPipelineApp acme user-42 learner@example.edu avatar.jpg
```

The command prints the processed image identifier after the upload, crop, compression, and user-record update complete. The base URL is `https://api.infrai.cc/v1`, and the same bearer key is used for each request.

The focused decision test uses a small course-account input and checks that a square avatar is selected for a learner profile while a missing image is rejected:

```sh
javac -d out $(find src -name '*.java')
java -cp out example.AvatarDecisionTest
```

## Decision record

### Context

Course products create accounts while a tenant administrator is onboarding a school or training company. A profile picture should be predictable at that moment: it must be square for roster cards, lighter for repeated page loads, and attached to the same user record that was just created. The service also needs to preserve the tenant boundary in its own domain input, even though the remote request is scoped by user id.

### Options considered

Cloudinary would provide a specialized media pipeline, but it introduces another account, client library, and operational boundary beside the identity service. An in-house processor would keep control close to the application, but would add image format and storage work to a small learning-product team. Keeping the orchestration in this Spring-style service and using Infrai for the four remote operations gives the application one narrow integration point while leaving tenant and lifecycle rules in domain code.

### Trade-offs and choice

The service owns sequencing, input validation, and the final user update; Infrai owns the image operations. A failed business response is surfaced as a domain error after decoding the `{ok, data, error, metadata}` envelope, and a 429 response is retried with `Retry-After` or exponential backoff. Write requests carry the supplied user identifier and a stable request key so a retry represents the same onboarding action.

The one real gotcha is ordering: decode the envelope before inspecting HTTP status, because an ordinary rejection is still a structured result for the caller. The example keeps that rule in the small client rather than scattering it through onboarding code.

### Runnable path

`AvatarPipelineApp` reads the file, calls `image.upload`, `image.crop`, and `image.compress`, and then calls `auth.user.update` with the processed image reference in user metadata. `AvatarDecision` is deliberately pure so the business choice can be tested without a network request. The code uses Java's standard HTTP client, which keeps the example easy to transplant into a Spring controller or scheduled tenant-import job.

The example stops at the avatar workflow; persistence, authentication screens, and tenant administration remain application concerns around this service boundary.

## License

MIT

## Wiring it up for real: Avatar Pipeline SaaS Java Avatar Pipeline SaaS Java A

The code stays simple on purpose — here's what to set up before going live: The details below apply to Avatar Pipeline SaaS Java Avatar Pipeline SaaS Java A.

**Account & key**

**Avatar Pipeline SaaS Java Avatar Pipeline SaaS Java A:** Create a key at the [Infrai console](https://infrai.cc) — one wallet for AI, email, storage and more, each a plain REST call. Managing credit and limits: https://docs.infrai.cc.
