/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

#include "gtest/gtest.h"

#include "mozilla/gtest/MozAssertions.h"
#include "nsXPCOM.h"

extern "C" nsresult Rust_TestTorServiceWaitUntilConnected(bool forFailure,
                                                          bool* connected);
extern "C" nsresult Rust_TestTorServiceWaitUntilConnectedTwice(bool* connected);

TEST(TorService, WaitUntilConnected)
{
  bool connected = false;
  EXPECT_NS_SUCCEEDED(Rust_TestTorServiceWaitUntilConnected(false, &connected));
  EXPECT_TRUE(connected);
}

TEST(TorService, WaitUntilConnectedTimeout)
{
  bool connected = true;
  EXPECT_NS_SUCCEEDED(Rust_TestTorServiceWaitUntilConnected(true, &connected));
  EXPECT_TRUE(!connected);
}

TEST(TorService, WaitUntilConnectedTwice)
{
  bool connected = false;
  EXPECT_NS_SUCCEEDED(Rust_TestTorServiceWaitUntilConnectedTwice(&connected));
  EXPECT_TRUE(connected);
}
