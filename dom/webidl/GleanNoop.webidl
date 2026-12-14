/* -*- Mode: IDL; tab-width: 2; indent-tabs-mode: nil; c-basic-offset: 2 -*- */
/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

/**
 * Stands in for every metric when the Glean metrics are no-op stubs.
 * Those builds leave out the tables that map a metric name to its type,
 * so Glean.<category>.<metric> can't return the typed metric object and
 * returns one of these instead.
 * It has every operation of the metric interfaces in GleanMetrics.webidl,
 * merged and de-duplicated, so keep it in sync with that file: calling an
 * operation that is missing here throws a TypeError in JS.
 * Every property lookup returns another no-op metric, so labeled metrics
 * work too.
 * Extra arguments are ignored, so the operations take none.
 */
[Func="GleanWebidlEnabled", Exposed=Window]
interface GleanNoopMetric : GleanMetric {
  getter GleanNoopMetric (DOMString identifier);

  GleanNoopMetric get();
  undefined accumulate();
  undefined accumulateSamples();
  undefined accumulateSingleSample();
  undefined add();
  undefined addToDenominator();
  undefined addToNumerator();
  undefined cancel();
  undefined generateAndSet();
  undefined _record();
  undefined set();
  undefined setRaw();
  undefined start();
  undefined stop();
  undefined stopAndAccumulate();
  undefined testAccumulateRawMillis();
  undefined testGetValue();
};
