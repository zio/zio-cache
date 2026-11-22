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

/**
 * Helpers for building time to live functions, as accepted by `Cache.makeWith`
 * and `ScopedCache.makeWith`.
 */
object TimeToLive {

  /**
   * Returns a time to live function that adds randomized jitter to the base
   * time to live.
   *
   * The `min` and `max` parameters control the bounds within which the base
   * time to live is randomly scaled. `min` must be non-negative and must not be
   * greater than `max`.
   *
   * A time to live of `Duration.Infinity` is returned unchanged.
   */
  def jittered[Error, Value](
    timeToLive: Exit[Error, Value] => Duration,
    min: Double,
    max: Double
  ): Exit[Error, Value] => Duration = {
    require(
      0.0 <= min && min <= max,
      s"min must be non-negative and not greater than max, but min = $min and max = $max"
    )

    (exit: Exit[Error, Value]) => {
      val ttl = timeToLive(exit)
      if (ttl == Duration.Infinity) ttl
      else {
        val d        = ttl.toNanos
        val random   = scala.util.Random.nextDouble()
        val jittered = d * min * (1 - random) + d * max * random
        Duration.fromNanos(jittered.toLong)
      }
    }
  }
}
