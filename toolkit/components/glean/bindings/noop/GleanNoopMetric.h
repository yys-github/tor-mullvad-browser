/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

#ifndef mozilla_dom_GleanNoopMetric_h
#define mozilla_dom_GleanNoopMetric_h

#include "mozilla/glean/bindings/GleanMetric.h"
#include "nsStringFwd.h"
#include "nsTArrayForwardDeclare.h"

namespace mozilla::dom {

/**
 * Implements the GleanNoopMetric interface from dom/webidl/GleanNoop.webidl,
 * which explains why it exists. Its methods follow the operations declared
 * there.
 */
class GleanNoopMetric final : public glean::GleanMetric {
 public:
  explicit GleanNoopMetric(nsISupports* aParent) : GleanMetric(aParent) {}

  JSObject* WrapObject(JSContext* aCx,
                       JS::Handle<JSObject*> aGivenProto) override;

  already_AddRefed<GleanNoopMetric> NamedGetter(const nsAString& aName,
                                                bool& aFound);
  bool NameIsEnumerable(const nsAString& aName) { return false; }
  void GetSupportedNames(nsTArray<nsString>& aNames) {}

  already_AddRefed<GleanNoopMetric> Get();
  void Accumulate() {}
  void AccumulateSamples() {}
  void AccumulateSingleSample() {}
  void Add() {}
  void AddToDenominator() {}
  void AddToNumerator() {}
  void Cancel() {}
  void GenerateAndSet() {}
  void Record() {}
  void Set() {}
  void SetRaw() {}
  void Start() {}
  void Stop() {}
  void StopAndAccumulate() {}
  void TestAccumulateRawMillis() {}
  void TestGetValue() {}

 private:
  virtual ~GleanNoopMetric() = default;
};

}  // namespace mozilla::dom

#endif /* mozilla_dom_GleanNoopMetric_h */
