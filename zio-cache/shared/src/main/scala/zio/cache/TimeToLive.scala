/*
 * Copyright 2020-2023 John A. De Goes and the ZIO Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package zio.cache

import zio.{Duration, Exit}

import java.util.concurrent.ThreadLocalRandom

/**
 * Helpers for building time to live functions, as accepted by `Cache.makeWith`
 * and `ScopedCache.makeWith`.
 */
object TimeToLive {

  /**
   * Returns a time to live function that adds random jitter to the time to live
   * computed by the specified function.
   *
   * The `min` and `max` parameters are the factors that bound the returned time
   * to live: every result lies between `timeToLive(exit) * min` and
   * `timeToLive(exit) * max`. For example, `min = 0.9` and `max = 1.1` spread
   * the time to live by ±10%. Jitter helps prevent many entries from expiring
   * at the same time, which would make all their lookups run at once.
   *
   * `min` must be non-negative and not greater than `max`. A time to live of
   * `Duration.Infinity` is returned unchanged.
   */
  def jittered[Error, Value](
    timeToLive: Exit[Error, Value] => Duration,
    min: Double,
    max: Double
  ): Exit[Error, Value] => Duration =
    jittered(timeToLive, min, max, () => ThreadLocalRandom.current().nextDouble())

  /**
   * Returns a time to live function that adds random jitter to the time to live
   * computed by the specified function, using the specified source of
   * randomness.
   *
   * `random` must return a value in the range `[0, 1)`. This variant is useful
   * for tests that need deterministic jitter.
   */
  def jittered[Error, Value](
    timeToLive: Exit[Error, Value] => Duration,
    min: Double,
    max: Double,
    random: () => Double
  ): Exit[Error, Value] => Duration = {
    require(
      0.0 <= min && min <= max,
      s"min must be non-negative and not greater than max, but min = $min and max = $max"
    )

    (exit: Exit[Error, Value]) => {
      val ttl = timeToLive(exit)
      if (ttl == Duration.Infinity) ttl
      else {
        val factor = min + (max - min) * random()
        Duration.fromNanos((ttl.toNanos * factor).toLong)
      }
    }
  }
}
