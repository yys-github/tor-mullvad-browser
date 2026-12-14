/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

#include "mozilla/dom/GleanNoopMetric.h"

#include "mozilla/dom/GleanNoopBinding.h"

namespace mozilla::dom {

JSObject* GleanNoopMetric::WrapObject(JSContext* aCx,
                                      JS::Handle<JSObject*> aGivenProto) {
  return GleanNoopMetric_Binding::Wrap(aCx, this, aGivenProto);
}

already_AddRefed<GleanNoopMetric> GleanNoopMetric::NamedGetter(
    const nsAString& aName, bool& aFound) {
  aFound = true;
  return MakeAndAddRef<GleanNoopMetric>(mParent);
}

already_AddRefed<GleanNoopMetric> GleanNoopMetric::Get() {
  return MakeAndAddRef<GleanNoopMetric>(mParent);
}

}  // namespace mozilla::dom
